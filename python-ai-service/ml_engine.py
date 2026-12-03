from pathlib import Path
from datetime import datetime, timezone

import joblib
import logging
import os
import tempfile
import threading
import warnings

import sklearn
from sklearn.ensemble import IsolationForest
from sklearn.feature_extraction.text import TfidfVectorizer


MODEL_PATH = Path(__file__).with_name("anomaly_model.joblib")

logger = logging.getLogger("incidentra.anomaly")

MODEL_VERSION = 4
MODEL_SCHEMA_VERSION = 1

MIN_TRAINING_SAMPLES = 10
MAX_TRAINING_SAMPLES = 5000

ALLOWED_LEVELS = {
    "INFO",
    "WARNING",
    "ERROR",
    "CRITICAL"
}

FEATURE_CONFIG = {
    "max_features": 300,
    "ngram_range": (1, 2),
    "sublinear_tf": True,
    "strip_accents": "unicode",
    "lowercase": True
}

MODEL_CONFIG = {
    "n_estimators": 150,
    "contamination": 0.08,
    "random_state": 42,
    "n_jobs": -1
}


class AnomalyDetectionEngine:

    def __init__(self):

        self.vectorizer = self._create_vectorizer()
        self.model = self._create_model()

        self.is_trained = False
        self.training_samples = 0
        self.model_version = None
        self.model_metadata = {}

        # Protect the complete training, loading and prediction
        # operations against concurrent model modifications.
        self._lock = threading.RLock()

        self._load_model()

    # =================================================
    # MODEL CONFIGURATION
    # =================================================

    @staticmethod
    def _create_vectorizer():

        return TfidfVectorizer(
            **FEATURE_CONFIG
        )

    @staticmethod
    def _create_model():

        return IsolationForest(
            **MODEL_CONFIG
        )

    # =================================================
    # TEXT PREPARATION
    # =================================================

    @staticmethod
    def _prepare_text(log):

        if not isinstance(log, dict):

            raise ValueError(
                "Each log must be a dictionary."
            )

        application = log.get("application", "")
        message = log.get("message", "")

        if not isinstance(application, str):
            raise ValueError(
                "Log application must be a string."
            )

        if not isinstance(message, str):
            raise ValueError(
                "Log message must be a string."
            )

        application = application.strip()
        message = message.strip()

        level = str(
            log.get("level", "INFO")
        ).strip().upper()

        if not application:

            raise ValueError(
                "Log application cannot be empty."
            )

        if len(application) > 120:

            raise ValueError(
                "Application name cannot exceed 120 characters."
            )

        if not message:

            raise ValueError(
                "Log message cannot be empty."
            )

        if len(message) > 5000:

            raise ValueError(
                "Log message cannot exceed 5000 characters."
            )

        if level not in ALLOWED_LEVELS:

            raise ValueError(
                f"Unsupported log level: {level}"
            )

        return f"{application} {level} {message}"

    # =================================================
    # MODEL VALIDATION
    # =================================================

    @staticmethod
    def _validate_saved_model(saved_model):

        if not isinstance(saved_model, dict):

            raise ValueError(
                "Saved model must contain a dictionary."
            )

        vectorizer = saved_model.get("vectorizer")
        model = saved_model.get("model")

        if not isinstance(
            vectorizer,
            TfidfVectorizer
        ):

            raise ValueError(
                "Invalid saved TF-IDF vectorizer."
            )

        if not isinstance(
            model,
            IsolationForest
        ):

            raise ValueError(
                "Invalid saved Isolation Forest model."
            )

        if not hasattr(vectorizer, "vocabulary_"):

            raise ValueError(
                "Saved vectorizer has not been fitted."
            )

        if not hasattr(model, "estimators_"):

            raise ValueError(
                "Saved Isolation Forest model has not been trained."
            )

        if not model.estimators_:

            raise ValueError(
                "Saved model contains no trained estimators."
            )

        feature_names = vectorizer.get_feature_names_out()

        if model.n_features_in_ != len(feature_names):

            raise ValueError(
                "Saved model and vectorizer feature dimensions differ."
            )

        schema_version = saved_model.get(
            "schema_version",
            0
        )

        if not isinstance(schema_version, int):

            raise ValueError(
                "Invalid model schema version."
            )

        if schema_version > MODEL_SCHEMA_VERSION:

            raise ValueError(
                "Saved model uses an unsupported newer schema."
            )

        training_samples = saved_model.get(
            "training_samples",
            0
        )

        if (
            not isinstance(training_samples, int)
            or training_samples < 0
        ):

            raise ValueError(
                "Invalid saved training sample count."
            )

        return vectorizer, model

    # =================================================
    # MODEL LOADING
    # =================================================

    def _load_model(self):

        if not MODEL_PATH.exists():

            logger.warning(
                "No trained Isolation Forest model found at %s",
                MODEL_PATH
            )

            return

        try:

            with self._lock:

                saved_model = joblib.load(
                    MODEL_PATH
                )

                vectorizer, model = (
                    self._validate_saved_model(saved_model)
                )

                saved_sklearn_version = saved_model.get(
                    "sklearn_version"
                )

                if (
                    saved_sklearn_version
                    and saved_sklearn_version != sklearn.__version__
                ):

                    warnings.warn(
                        "Saved model was trained with scikit-learn "
                        f"{saved_sklearn_version}, while the current "
                        f"version is {sklearn.__version__}. "
                        "Compatibility must be verified.",
                        RuntimeWarning
                    )

                self.vectorizer = vectorizer
                self.model = model

                self.training_samples = saved_model.get(
                    "training_samples",
                    0
                )

                self.model_version = saved_model.get(
                    "version",
                    "LEGACY"
                )

                self.model_metadata = {
                    "schema_version": saved_model.get(
                        "schema_version",
                        0
                    ),
                    "algorithm": saved_model.get(
                        "algorithm",
                        "Isolation Forest"
                    ),
                    "sklearn_version": saved_sklearn_version,
                    "trained_at": saved_model.get(
                        "trained_at"
                    ),
                    "feature_count": saved_model.get(
                        "features",
                        model.n_features_in_
                    ),
                    "training_applications": saved_model.get(
                        "training_applications",
                        []
                    ),
                    "training_level_distribution": saved_model.get(
                        "training_level_distribution",
                        {}
                    )
                }

                self.is_trained = True

            logger.info(
                "Isolation Forest model loaded successfully. "
                "Training samples: %s",
                self.training_samples
            )

        except Exception:

            logger.exception(
                "Unable to load the saved anomaly model."
            )

            with self._lock:

                self.vectorizer = self._create_vectorizer()
                self.model = self._create_model()

                self.is_trained = False
                self.training_samples = 0
                self.model_version = None
                self.model_metadata = {}

    # =================================================
    # TRAINING DATA VALIDATION
    # =================================================

    def _prepare_training_data(self, logs):

        if not isinstance(logs, list):

            raise ValueError(
                "Training data must be a list."
            )

        if len(logs) < MIN_TRAINING_SAMPLES:

            raise ValueError(
                f"At least {MIN_TRAINING_SAMPLES} logs "
                "are required for training."
            )

        if len(logs) > MAX_TRAINING_SAMPLES:

            raise ValueError(
                f"A maximum of {MAX_TRAINING_SAMPLES} logs "
                "can be trained at once."
            )

        texts = []
        normalized_logs = []

        applications = set()
        level_distribution = {
            level: 0 for level in ALLOWED_LEVELS
        }

        for log in logs:

            text = self._prepare_text(log)

            application = log["application"].strip()
            level = str(
                log.get("level", "INFO")
            ).strip().upper()

            message = log["message"].strip()

            texts.append(text)

            normalized_logs.append({
                "id": log.get("id"),
                "application": application,
                "level": level,
                "message": message
            })

            applications.add(application)
            level_distribution[level] += 1

        return (
            texts,
            normalized_logs,
            sorted(applications),
            level_distribution
        )

    # =================================================
    # MODEL TRAINING
    # =================================================

    def train(self, logs):

        if not isinstance(logs, list):

            return {
                "status": "INVALID_DATA",
                "message": "Training data must be a list.",
                "model_saved": False
            }

        if len(logs) < MIN_TRAINING_SAMPLES:

            return {
                "status": "INSUFFICIENT_DATA",
                "message": (
                    f"At least {MIN_TRAINING_SAMPLES} logs "
                    "are required for training."
                ),
                "samples": len(logs),
                "model_saved": False
            }

        if len(logs) > MAX_TRAINING_SAMPLES:

            return {
                "status": "INVALID_DATA",
                "message": (
                    f"A maximum of {MAX_TRAINING_SAMPLES} "
                    "logs can be trained at once."
                ),
                "model_saved": False
            }

        # The lock covers the complete training and saving process.
        # This prevents two training requests from overwriting
        # each other's model state.

        with self._lock:

            temporary_path = None

            try:

                (
                    texts,
                    normalized_logs,
                    applications,
                    level_distribution
                ) = self._prepare_training_data(logs)

                # Create fresh model instances.

                new_vectorizer = self._create_vectorizer()

                features = new_vectorizer.fit_transform(
                    texts
                )

                if features.shape[1] == 0:

                    raise ValueError(
                        "No meaningful text features found."
                    )

                new_model = self._create_model()

                predictions = new_model.fit_predict(
                    features
                )

                anomalies = []

                for index, prediction in enumerate(predictions):

                    if prediction == -1:

                        anomalies.append(
                            normalized_logs[index]
                        )

                # Prepare complete model metadata.

                trained_at = datetime.now(
                    timezone.utc
                ).isoformat()

                model_data = {
                    "vectorizer": new_vectorizer,
                    "model": new_model,

                    "algorithm": "Isolation Forest",

                    "training_samples": len(logs),
                    "features": features.shape[1],

                    "version": MODEL_VERSION,
                    "schema_version": MODEL_SCHEMA_VERSION,

                    "sklearn_version": sklearn.__version__,

                    "trained_at": trained_at,

                    "feature_config": FEATURE_CONFIG.copy(),
                    "model_config": MODEL_CONFIG.copy(),

                    "training_applications": applications,

                    "training_level_distribution": (
                        level_distribution
                    ),

                    "data_characteristics": {
                        "unique_applications": len(applications),
                        "log_level_distribution": (
                            level_distribution
                        ),
                        "anomalies_identified_during_training": (
                            len(anomalies)
                        )
                    }
                }

                # Save to a temporary file first.

                fd, temporary_path = tempfile.mkstemp(
                    suffix=".joblib",
                    prefix="incidentra_anomaly_",
                    dir=str(MODEL_PATH.parent)
                )

                os.close(fd)

                joblib.dump(
                    model_data,
                    temporary_path
                )

                # Verify the saved artifact before activation.

                verification_model = joblib.load(
                    temporary_path
                )

                self._validate_saved_model(
                    verification_model
                )

                # Atomically replace the previous model.

                os.replace(
                    temporary_path,
                    MODEL_PATH
                )

                temporary_path = None

                # Activate the newly trained model.

                self.vectorizer = new_vectorizer
                self.model = new_model

                self.training_samples = len(logs)
                self.model_version = MODEL_VERSION

                self.model_metadata = {
                    "schema_version": MODEL_SCHEMA_VERSION,
                    "algorithm": "Isolation Forest",
                    "sklearn_version": sklearn.__version__,
                    "trained_at": trained_at,
                    "feature_count": features.shape[1],
                    "training_applications": applications,
                    "training_level_distribution": (
                        level_distribution
                    )
                }

                self.is_trained = True

                logger.info(
                    "Isolation Forest successfully trained "
                    "on %s logs.",
                    len(logs)
                )

                return {
                    "status": "TRAINED",
                    "algorithm": "Isolation Forest",

                    "training_samples": len(logs),

                    "features": features.shape[1],

                    "anomalies_detected": len(anomalies),

                    "model_saved": True,

                    "model_version": MODEL_VERSION,

                    "schema_version": MODEL_SCHEMA_VERSION,

                    "sklearn_version": sklearn.__version__,

                    "trained_at": trained_at,

                    "training_applications": applications,

                    "training_level_distribution": (
                        level_distribution
                    ),

                    "anomalies": anomalies,

                    "limitations": (
                        "Isolation Forest identifies unusual "
                        "patterns in the training data. "
                        "Detected anomalies are not necessarily "
                        "confirmed application failures. "
                        "The contamination parameter is a model "
                        "configuration, not measured accuracy."
                    )
                }

            except (ValueError, KeyError, TypeError) as error:

                logger.exception(
                    "Anomaly model training failed."
                )

                return {
                    "status": "TRAINING_FAILED",
                    "message": str(error),
                    "model_saved": False
                }

            except Exception:

                logger.exception(
                    "Unexpected anomaly training error."
                )

                return {
                    "status": "TRAINING_FAILED",
                    "message": (
                        "An unexpected error occurred "
                        "during model training."
                    ),
                    "model_saved": False
                }

            finally:

                if (
                    temporary_path
                    and os.path.exists(temporary_path)
                ):

                    try:
                        os.remove(temporary_path)

                    except OSError:

                        logger.warning(
                            "Unable to remove temporary model file."
                        )

    # =================================================
    # ANOMALY PREDICTION
    # =================================================

    def predict(self, log):

        try:

            text = self._prepare_text(log)

            with self._lock:

                if not self.is_trained:

                    return {
                        "status": "MODEL_NOT_TRAINED",
                        "algorithm": "Isolation Forest",

                        "message": (
                            "Isolation Forest has not been trained. "
                            "Train the model before predicting anomalies."
                        ),

                        "is_anomaly": None,
                        "anomaly_score": None,

                        "score_type": "DECISION_FUNCTION"
                    }

                features = self.vectorizer.transform(
                    [text]
                )

                prediction = self.model.predict(
                    features
                )[0]

                score = self.model.decision_function(
                    features
                )[0]

                is_anomaly = bool(
                    prediction == -1
                )

                application = log["application"].strip()

                level = str(
                    log.get("level", "INFO")
                ).strip().upper()

                message = log["message"].strip()

            return {
                "status": "SUCCESS",

                "algorithm": "Isolation Forest",

                "is_anomaly": is_anomaly,

                "anomaly_score": round(
                    float(score),
                    6
                ),

                "score_type": "DECISION_FUNCTION",

                "score_interpretation": (
                    "Negative scores indicate anomalous "
                    "patterns; positive scores indicate "
                    "patterns within the learned range. "
                    "Scores are not probabilities."
                ),

                "interpretation": (
                    "Unusual log pattern detected."
                    if is_anomaly
                    else (
                        "Log pattern is within the model's "
                        "learned range."
                    )
                ),

                "application": application,
                "level": level,
                "message": message
            }

        except (ValueError, KeyError, TypeError) as error:

            logger.warning(
                "Invalid anomaly prediction input: %s",
                error
            )

            return {
                "status": "PREDICTION_FAILED",
                "message": str(error),

                "is_anomaly": None,
                "anomaly_score": None,

                "score_type": "DECISION_FUNCTION"
            }

        except Exception:

            logger.exception(
                "Unexpected anomaly prediction error."
            )

            return {
                "status": "PREDICTION_FAILED",

                "message": (
                    "Unable to evaluate this log."
                ),

                "is_anomaly": None,
                "anomaly_score": None,

                "score_type": "DECISION_FUNCTION"
            }

    # =================================================
    # MODEL STATUS
    # =================================================

    def get_status(self):

        with self._lock:

            return {
                "algorithm": "Isolation Forest",

                "is_trained": self.is_trained,

                "training_samples": self.training_samples,

                "model_version": self.model_version,

                "schema_version": self.model_metadata.get(
                    "schema_version"
                ),

                "model_exists": MODEL_PATH.exists(),

                "sklearn_version": self.model_metadata.get(
                    "sklearn_version"
                ),

                "trained_at": self.model_metadata.get(
                    "trained_at"
                ),

                "feature_count": self.model_metadata.get(
                    "feature_count"
                ),

                "training_applications": self.model_metadata.get(
                    "training_applications",
                    []
                ),

                "training_level_distribution": (
                    self.model_metadata.get(
                        "training_level_distribution",
                        {}
                    )
                )
            }


# =====================================================
# GLOBAL MODEL INSTANCE
# =====================================================

anomaly_engine = AnomalyDetectionEngine()