import json
import random
from pathlib import Path
from datetime import datetime, timedelta, timezone

OUTPUT_PATH = Path(__file__).with_name("severity_training_logs_v4.json")
random.seed(20261208)

applications = [
    "CVR-CampusConnect",
    "payment-service",
    "attendance-service",
    "library-service",
    "exam-service",
    "authentication-service",
    "inventory-service",
    "notification-service",
]

scenarios = {
    "LOW": [
        "Student course enrollment record saved successfully",
        "Payment receipt generated and stored successfully",
        "Attendance report exported successfully",
        "Library reservation confirmed successfully",
        "Examination results retrieved successfully",
        "Student profile update completed successfully",
        "Authentication token refreshed successfully",
        "Inventory stock report generated successfully",
        "Notification queue processed successfully",
        "Database backup verification completed successfully",
        "Faculty timetable retrieved successfully",
        "Student document validation completed successfully",
        "Application health endpoint returned normal status",
        "Payment reconciliation completed successfully",
        "Library catalogue index refreshed successfully",
        "Examination hall allocation completed successfully",
        "Attendance synchronization completed successfully",
        "User password update completed successfully",
        "Application cache refreshed successfully",
        "Background report generation completed successfully",
    ],
    "MEDIUM": [
        "Database query latency increased for a limited number of requests",
        "Payment confirmation callback arrived later than expected",
        "Attendance synchronization encountered a temporary retry",
        "Library catalogue search returned intermittent delays",
        "Examination timetable requests experienced elevated latency",
        "Authentication token refresh temporarily failed for some sessions",
        "Inventory updates were delayed during background synchronization",
        "Notification delivery queue accumulated a temporary backlog",
        "Student profile requests intermittently returned gateway timeout",
        "File upload processing required an additional retry",
        "API response time exceeded the normal service target",
        "Database connections briefly exceeded the preferred usage level",
        "Payment gateway returned intermittent service unavailable responses",
        "Scheduled report generation started later than expected",
        "Some users experienced temporary session expiration",
        "Attendance records were briefly out of synchronization",
        "External identity provider response time increased",
        "Application cache refresh took longer than expected",
        "A small number of examination submissions required retries",
        "Background job processing fell behind its normal schedule",
    ],
    "HIGH": [
        "Payment service repeatedly failed to authorize transactions for multiple users",
        "Attendance service consistently failed to save submitted records",
        "Primary database connection pool became exhausted",
        "Authentication service repeatedly rejected valid credentials",
        "Examination submission API returned persistent server errors",
        "Library service lost connectivity to its primary database",
        "Inventory synchronization stopped across multiple application instances",
        "Notification processing service stopped consuming queued messages",
        "Student registration requests consistently failed across departments",
        "Multiple application instances repeatedly failed health checks",
        "Payment reconciliation jobs failed across consecutive processing cycles",
        "Database transaction failures affected several core application functions",
        "Faculty portal became unavailable to multiple departments",
        "Application memory utilization remained above its critical operating threshold",
        "API gateway repeatedly failed to reach core backend services",
        "Student records service returned persistent database errors",
        "Background processing workers stopped unexpectedly",
        "Authentication requests failed across multiple active sessions",
        "Examination result processing repeatedly failed for submitted records",
        "Application server restarted repeatedly during normal workload",
    ],
    "CRITICAL": [
        "Campus application outage prevented all users from accessing core services",
        "Primary production database became unavailable to every application service",
        "Confirmed unauthorized access exposed confidential student records",
        "Critical payment data integrity failure halted all transaction processing",
        "All campus authentication services became unavailable",
        "Confirmed security breach compromised confidential examination records",
        "Production database corruption made essential student records inaccessible",
        "Multiple core application services became unavailable simultaneously",
        "Confirmed ransomware activity disrupted production application operations",
        "Campus-wide outage stopped examination submission services",
        "Critical infrastructure failure halted all payment processing",
        "Production identity service failure prevented all users from signing in",
        "Confirmed unauthorized administrative access compromised production systems",
        "Critical data integrity failure affected institution-wide student records",
        "Primary and recovery database services both became unavailable",
        "Production application outage interrupted every department's core workflows",
        "Confirmed exposure of confidential financial records required incident response",
        "Critical network outage disconnected all production application services",
        "All payment transaction processing stopped after a production database failure",
        "Disaster recovery restoration failed and critical production data remained unavailable",
    ],
}

logs = []
start_time = datetime.now(timezone.utc) - timedelta(days=45)

for severity, messages in scenarios.items():
    for scenario_number, message in enumerate(messages, start=1):
        for application in applications:
            timestamp = start_time + timedelta(minutes=len(logs) * 3)

            logs.append({
                "id": len(logs) + 1,
                "application": application,
                "level": severity,
                "message": message,
                "timestamp": timestamp.isoformat(),
                "severity": severity,
                "source": "SYNTHETIC_V4",
                "scenario_id": f"{severity}_{scenario_number:03d}",
            })

random.shuffle(logs)

for index, record in enumerate(logs, start=1):
    record["id"] = index

# Validate before writing.
seen = set()
for record in logs:
    key = (
        record["application"].strip().lower(),
        record["message"].strip().lower(),
    )
    if key in seen:
        raise ValueError(f"Duplicate application/message pair: {key}")
    seen.add(key)

expected = len(applications) * sum(len(v) for v in scenarios.values())
if len(logs) != expected:
    raise ValueError(f"Expected {expected} records, got {len(logs)}")

with OUTPUT_PATH.open("w", encoding="utf-8") as file:
    json.dump(logs, file, indent=2)

print("V4 dataset generated successfully.")
print("Output:", OUTPUT_PATH)
print("Total records:", len(logs))
print("Applications:", len(applications))
print("Unique scenario messages:", sum(len(v) for v in scenarios.values()))
print("Duplicate application/message pairs:", 0)
print("Source: SYNTHETIC_V4")
print("\nSeverity distribution:")

for severity in scenarios:
    count = sum(record["severity"] == severity for record in logs)
    print(f"{severity}: {count}")