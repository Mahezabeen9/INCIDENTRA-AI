
import json
import os
import re
import tempfile
from pathlib import Path
from collections import Counter, defaultdict
from datetime import datetime, timezone

import joblib
import sklearn

from sklearn.ensemble import RandomForestClassifier
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import (
    accuracy_score,
    classification_report,
    confusion_matrix,
    f1_score,
)
from sklearn.model_selection import GroupShuffleSplit
from sklearn.pipeline import Pipeline
from sklearn.svm import LinearSVC


# =====================================================
# CONFIGURATION
# =====================================================

BASE_DIR = Path(__file__).resolve().parent

DATASET_PATHS = [
    BASE_DIR / "severity_training_logs.json",
    BASE_DIR / "severity_training_logs_v2.json",
    BASE_DIR / "severity_training_logs_v4.json",
]

CANDIDATE_PATH = BASE_DIR / "severity_model_v4_candidate.joblib"

CLASSES = ["CRITICAL", "HIGH", "LOW", "MEDIUM"]

RANDOM_STATE = 42
MINIMUM_TEMPLATES_PER_CLASS = 5

FEATURE_CONFIG = {
    "max_features": 1000,
    "ngram_range": (1, 2),
    "sublinear_tf": True,
}


# =====================================================
# MESSAGE NORMALIZATION
# =====================================================

CONTEXTS = [
    "reported by the application monitoring service",
    "observed during normal operating hours",
    "detected during peak student activity",
    "reported by the backend service",
    "observed in production environment",
    "recorded in application monitoring logs",
    "during normal operating hours",
    "while processing student requests",
    "during peak application traffic",
    "after the latest service restart",
    "while handling concurrent requests",
    "during scheduled background processing",
    "after a configuration update",
    "while communicating with the database",
    "during a user session",
    "while processing an API request",
]


def normalize_template(message):
    message = str(message).strip()

    for context in sorted(CONTEXTS, key=len, reverse=True):
        if message.lower().endswith(context.lower()):
            message = message[:-len(context)].rstrip(" -")
            break

    message = message.lower()
    message = re.sub(r"\s+", " ", message)
    message = re.sub(r"[.!?,;:]+$", "", message)

    return message.strip()


# =====================================================
# DATASET LOADING AND VALIDATION
# =====================================================

def load_dataset():

    raw_records = []

    for path in DATASET_PATHS:

        if not path.exists():
            raise FileNotFoundError(
                f"Dataset not found: {path}"
            )

        with path.open("r", encoding="utf-8") as file:
            records = json.load(file)

        if not isinstance(records, list):
            raise ValueError(
                f"Dataset must contain a list: {path.name}"
            )

        for record in records:

            if not isinstance(record, dict):
                raise ValueError(
                    f"Invalid record in {path.name}"
                )

            application = record.get("application")
            message = record.get("message")
            severity = record.get("severity")

            if not all(
                isinstance(value, str) and value.strip()
                for value in [application, message, severity]
            ):
                raise ValueError(
                    f"Missing application, message or severity "
                    f"in {path.name}"
                )

            severity = severity.strip().upper()

            if severity not in CLASSES:
                raise ValueError(
                    f"Invalid severity: {severity}"
                )

            raw_records.append({
                "application": application.strip(),
                "message": message.strip(),
                "severity": severity,
                "source": str(record.get("source", "UNKNOWN")),
            })

    return raw_records


def prepare_dataset(records):

    template_labels = defaultdict(set)
    unique_records = {}

    for record in records:

        template = normalize_template(record["message"])

        if not template:
            raise ValueError("Empty normalized message template.")

        severity = record["severity"]
        application = record["application"].lower()

        template_labels[template].add(severity)

        key = (application, template)

        if key not in unique_records:
            unique_records[key] = {
                "application": record["application"],
                "message": template,
                "severity": severity,
            }

        elif unique_records[key]["severity"] != severity:
            raise ValueError(
                f"Conflicting labels for {key}: "
                f"{unique_records[key]['severity']} and {severity}"
            )

    conflicts = {
        template: labels
        for template, labels in template_labels.items()
        if len(labels) > 1
    }

    if conflicts:
        raise ValueError(
            f"Found {len(conflicts)} templates with conflicting labels."
        )

    prepared = list(unique_records.values())

    class_counts = Counter(
        record["severity"] for record in prepared
    )

    if set(class_counts) != set(CLASSES):
        raise ValueError(
            "All four severity classes must be present."
        )

    for severity in CLASSES:
        count = sum(
            1 for template, labels in template_labels.items()
            if severity in labels
        )

        if count < MINIMUM_TEMPLATES_PER_CLASS:
            raise ValueError(
                f"Not enough unique templates for {severity}: {count}"
            )

    texts = [
        f"{record['application']} {record['message']}"
        for record in prepared
    ]

    labels = [record["severity"] for record in prepared]

    groups = [
        normalize_template(record["message"])
        for record in prepared
    ]

    return texts, labels, groups, class_counts, len(template_labels)


# =====================================================
# THREE-WAY GROUP SPLIT
# =====================================================

def create_three_way_split(texts, labels, groups):

    required = set(CLASSES)

    for seed in range(RANDOM_STATE, RANDOM_STATE + 200):

        # First: reserve the independent test partition.

        first_split = GroupShuffleSplit(
            n_splits=1,
            test_size=0.20,
            random_state=seed,
        )

        train_val_idx, test_idx = next(
            first_split.split(texts, labels, groups)
        )

        if (
            set(labels[i] for i in train_val_idx) != required
            or set(labels[i] for i in test_idx) != required
        ):
            continue

        # Second: separate training and validation.

        train_val_texts = [texts[i] for i in train_val_idx]
        train_val_labels = [labels[i] for i in train_val_idx]
        train_val_groups = [groups[i] for i in train_val_idx]

        second_split = GroupShuffleSplit(
            n_splits=1,
            test_size=0.25,
            random_state=seed + 1000,
        )

        train_local, validation_local = next(
            second_split.split(
                train_val_texts,
                train_val_labels,
                train_val_groups,
            )
        )

        train_idx = [train_val_idx[i] for i in train_local]
        validation_idx = [
            train_val_idx[i] for i in validation_local
        ]

        partitions = [train_idx, validation_idx, list(test_idx)]

        if all(
            set(labels[i] for i in partition) == required
            for partition in partitions
        ):

            # Explicitly verify that no template crosses partitions.

            train_groups = {groups[i] for i in train_idx}
            validation_groups = {
                groups[i] for i in validation_idx
            }
            test_groups = {groups[i] for i in test_idx}

            if (
                train_groups.isdisjoint(validation_groups)
                and train_groups.isdisjoint(test_groups)
                and validation_groups.isdisjoint(test_groups)
            ):
                return train_idx, validation_idx, list(test_idx)

    raise ValueError(
        "Could not create three valid group-based partitions. "
        "More independently labelled templates may be required."
    )


# =====================================================
# MODEL CREATION
# =====================================================

def create_models():

    return {
        "Random Forest": Pipeline([
            ("tfidf", TfidfVectorizer(**FEATURE_CONFIG)),
            ("classifier", RandomForestClassifier(
                n_estimators=200,
                random_state=RANDOM_STATE,
                class_weight="balanced",
                n_jobs=-1,
            )),
        ]),

        "LinearSVC": Pipeline([
            ("tfidf", TfidfVectorizer(**FEATURE_CONFIG)),
            ("classifier", LinearSVC(
                class_weight="balanced",
                random_state=RANDOM_STATE,
            )),
        ]),

        "Logistic Regression": Pipeline([
            ("tfidf", TfidfVectorizer(**FEATURE_CONFIG)),
            ("classifier", LogisticRegression(
                max_iter=2000,
                class_weight="balanced",
                random_state=RANDOM_STATE,
            )),
        ]),
    }


# =====================================================
# EVALUATION
# =====================================================

def evaluate_model(model, texts, labels):

    predictions = model.predict(texts)

    return {
        "accuracy": round(
            float(accuracy_score(labels, predictions)), 4
        ),
        "macro_f1": round(
            float(f1_score(
                labels,
                predictions,
                labels=CLASSES,
                average="macro",
                zero_division=0,
            )), 4
        ),
        "classification_report": classification_report(
            labels,
            predictions,
            labels=CLASSES,
            output_dict=True,
            zero_division=0,
        ),
        "confusion_matrix": confusion_matrix(
            labels,
            predictions,
            labels=CLASSES,
        ).tolist(),
    }


# =====================================================
# TRAINING
# =====================================================

def main():

    print("=" * 60)
    print("INCIDENTRA AI - V3 CANDIDATE TRAINING")
    print("=" * 60)

    # Never overwrite an existing candidate.

    if CANDIDATE_PATH.exists():
        raise FileExistsError(
            f"Candidate already exists: {CANDIDATE_PATH}. "
            "Preserve it and choose a new output filename."
        )

    records = load_dataset()

    print("Raw records:", len(records))

    texts, labels, groups, class_counts, template_count = (
        prepare_dataset(records)
    )

    print("Unique application/template records:", len(texts))
    print("Unique message templates:", template_count)
    print("Class distribution:", dict(class_counts))

    train_idx, validation_idx, test_idx = create_three_way_split(
        texts, labels, groups
    )

    def select(items, indices):
        return [items[i] for i in indices]

    x_train = select(texts, train_idx)
    y_train = select(labels, train_idx)

    x_validation = select(texts, validation_idx)
    y_validation = select(labels, validation_idx)

    x_test = select(texts, test_idx)
    y_test = select(labels, test_idx)

    print("\nPartition sizes:")
    print("Training:", len(train_idx))
    print("Validation:", len(validation_idx))
    print("Testing:", len(test_idx))

    # Compare models using validation data only.

    comparison = {}
    models = create_models()

    for name, model in models.items():

        print(f"\nTraining {name}...")

        model.fit(x_train, y_train)

        comparison[name] = evaluate_model(
            model,
            x_validation,
            y_validation,
        )

        print(
            f"Validation accuracy: "
            f"{comparison[name]['accuracy']}"
        )

        print(
            f"Validation macro F1: "
            f"{comparison[name]['macro_f1']}"
        )

    best_name = max(
        comparison,
        key=lambda name: comparison[name]["macro_f1"],
    )

    print("\nSelected model:", best_name)

    # Refit selected model using training + validation data.
    # The independent test set remains untouched until evaluation.

    final_model = create_models()[best_name]

    x_train_validation = x_train + x_validation
    y_train_validation = y_train + y_validation

    final_model.fit(
        x_train_validation,
        y_train_validation,
    )

    test_metrics = evaluate_model(
        final_model,
        x_test,
        y_test,
    )

    print("\nINDEPENDENT TEST RESULTS")
    print("Accuracy:", test_metrics["accuracy"])
    print("Macro F1:", test_metrics["macro_f1"])
    print("\nConfusion matrix:")
    print(test_metrics["confusion_matrix"])

    print("\nPer-class report:")

    for severity in CLASSES:
        print(
            severity,
            test_metrics["classification_report"][severity],
        )

    # Save a separate candidate artifact.

    metadata = {
        "version": 4,
        "schema_version": 3,
        "algorithm": best_name,
        "training_samples": len(x_train_validation),
        "testing_samples": len(x_test),
        "unique_templates": template_count,
        "class_distribution": dict(class_counts),
        "sklearn_version": sklearn.__version__,
        "trained_at": datetime.now(timezone.utc).isoformat(),
        "feature_config": FEATURE_CONFIG,
        "validation_comparison": comparison,
        "independent_test_metrics": test_metrics,
        "evaluation_method": "Three-way GroupShuffleSplit",
        "dataset_sources": sorted({
            record["source"] for record in records
        }),
        "dataset_note": (
            "All supplied datasets must be independently assessed. "
            "Synthetic data does not establish real-world accuracy."
        ),
    }

    artifact = {
        "model": final_model,
        "metadata": metadata,
    }

    temporary_path = None

    try:

        fd, temporary_path = tempfile.mkstemp(
            suffix=".joblib",
            prefix="incidentra_v4_candidate_",
            dir=str(BASE_DIR),
        )

        os.close(fd)

        joblib.dump(artifact, temporary_path)

        # Verify that the candidate can be loaded.

        verified = joblib.load(temporary_path)

        if not isinstance(verified, dict):
            raise ValueError("Candidate artifact format is invalid.")

        if "model" not in verified or "metadata" not in verified:
            raise ValueError("Candidate artifact is incomplete.")

        if not hasattr(verified["model"], "predict"):
            raise ValueError("Candidate model has no predict method.")

        # Recheck immediately before creating the candidate.

        if CANDIDATE_PATH.exists():
            raise FileExistsError(
                "Candidate appeared during training. "
                "Existing file was not overwritten."
            )

        os.replace(temporary_path, CANDIDATE_PATH)
        temporary_path = None

    finally:

        if temporary_path and os.path.exists(temporary_path):
            os.remove(temporary_path)

    print("\n" + "=" * 60)
    print("CANDIDATE TRAINING COMPLETED")
    print("=" * 60)
    print("Candidate artifact:", CANDIDATE_PATH)
    print("Selected algorithm:", best_name)
    print("Test macro F1:", test_metrics["macro_f1"])
    print("Active model was NOT changed.")
    print("Production services were NOT changed.")


if __name__ == "__main__":
    main()
