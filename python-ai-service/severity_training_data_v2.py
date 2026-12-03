import json
import random
from pathlib import Path
from datetime import datetime, timedelta, timezone


OUTPUT_PATH = Path(__file__).with_name(
    "severity_training_logs_v2.json"
)

random.seed(2026)

applications = [
    "CVR-CampusConnect",
    "payment-service",
    "attendance-service",
    "library-service",
    "exam-service",
    "authentication-service",
    "inventory-service",
    "notification-service"
]

scenarios = {

    "LOW": [
        "Student successfully logged into the campus portal",
        "Student profile information retrieved successfully",
        "Attendance records displayed without errors",
        "Examination timetable loaded successfully",
        "Library book search completed successfully",
        "Fee payment receipt generated successfully",
        "Faculty dashboard loaded successfully",
        "Student registration completed successfully",
        "Database health check completed successfully",
        "Notification delivered to student successfully",
        "Application API returned a successful response",
        "Student examination results retrieved successfully",
        "Library book availability information displayed",
        "Payment transaction completed successfully",
        "User session terminated normally",
        "Student course enrollment completed successfully",
        "Attendance report generated successfully",
        "Application backup completed successfully",
        "Faculty profile updated successfully",
        "Student document uploaded successfully",
        "Database connection established successfully",
        "Examination hall ticket generated successfully",
        "Password reset completed successfully",
        "Inventory records synchronized successfully",
        "Application service restarted successfully"
    ],

    "MEDIUM": [
        "Attendance dashboard response time increased slightly",
        "Student login request experienced intermittent delay",
        "Library search requests are responding slowly",
        "Payment gateway experienced a temporary timeout",
        "Notification delivery is delayed for some students",
        "Student profile requests occasionally return errors",
        "Database query execution time increased",
        "Examination timetable page loads intermittently slowly",
        "File upload request failed once and succeeded on retry",
        "API response latency increased during peak traffic",
        "Some attendance records are taking longer to synchronize",
        "Password reset requests are intermittently failing",
        "Temporary network interruption affected a few requests",
        "Payment confirmation notification was delayed",
        "Faculty dashboard experienced intermittent loading issues",
        "Student registration requests occasionally time out",
        "Library availability information is temporarily outdated",
        "Background notification processing is delayed",
        "Database connection attempts occasionally time out",
        "Some users experienced temporary session expiration",
        "Examination result requests returned intermittent errors",
        "Inventory synchronization is running behind schedule",
        "A small number of API requests returned HTTP 500",
        "Application memory consumption is higher than usual",
        "External authentication provider responded slowly"
    ],

    "HIGH": [
        "Attendance service repeatedly fails to process student submissions",
        "Payment processing service is unavailable for multiple users",
        "Database connection pool is exhausted",
        "Authentication service repeatedly rejects valid login requests",
        "Examination application submissions are failing across departments",
        "Multiple payment transactions are failing consistently",
        "Student registration API is returning repeated server errors",
        "Library database connections are failing repeatedly",
        "Application server is restarting unexpectedly",
        "Critical API endpoints are returning persistent HTTP 500 errors",
        "Attendance records cannot be saved for multiple students",
        "Payment database is rejecting new transaction requests",
        "Faculty portal is unavailable to multiple departments",
        "Background processing service has stopped unexpectedly",
        "Database response failures are increasing rapidly",
        "Student examination applications cannot be submitted",
        "Authentication requests are failing across multiple sessions",
        "Inventory database synchronization has stopped",
        "Application memory usage has reached a dangerous threshold",
        "Repeated connection failures are affecting core services",
        "Multiple application instances are reporting health check failures",
        "Notification service cannot process queued messages",
        "Student records API is consistently failing",
        "Database transaction processing is severely degraded",
        "Application requests are timing out across several modules"
    ],

    "CRITICAL": [
        "Production campus application is completely offline",
        "Primary database is unavailable and all application requests are failing",
        "All student authentication services have stopped",
        "Confirmed unauthorized access to confidential student records",
        "Production payment database has suffered catastrophic corruption",
        "All core campus application services are offline",
        "Confirmed ransomware activity detected on production infrastructure",
        "Student records database is permanently inaccessible",
        "All student registration requests are failing across the institution",
        "Complete application outage is affecting every department",
        "Critical data integrity failure has corrupted student records",
        "Confirmed security breach exposed confidential examination records",
        "Payment processing infrastructure has completely stopped",
        "Production database server has crashed and cannot recover",
        "All authentication requests are failing across the entire campus",
        "Primary application server and backup instance are both unavailable",
        "Critical infrastructure failure has stopped all examination services",
        "Unauthorized administrative access has compromised production systems",
        "Multiple core databases are unavailable simultaneously",
        "Campus-wide network failure has disconnected all application services",
        "Student information system has suffered catastrophic data loss",
        "Production application is unable to process any user requests",
        "Critical security intrusion has compromised application infrastructure",
        "All payment transactions and financial records are inaccessible",
        "Disaster recovery database restoration has failed"
    ]
}


contexts = [
    "reported by the application monitoring service",
    "observed during normal operating hours",
    "detected during peak student activity",
    "reported by the backend service",
    "observed in production environment",
    "recorded in application monitoring logs"
]


logs = []

start_time = datetime.now(timezone.utc) - timedelta(days=30)

for severity, messages in scenarios.items():

    for application in applications:

        for message in messages:

            selected_contexts = random.sample(
                contexts,
                4
            )

            for context in selected_contexts:

                timestamp = start_time + timedelta(
                    minutes=len(logs) * 2
                )

                logs.append({
                    "id": len(logs) + 1,
                    "application": application,
                    "level": severity,
                    "message": f"{message} - {context}",
                    "timestamp": timestamp.isoformat(),
                    "severity": severity,
                    "source": "SYNTHETIC_V2"
                })


random.shuffle(logs)

for index, log in enumerate(logs, start=1):
    log["id"] = index


with open(OUTPUT_PATH, "w", encoding="utf-8") as file:
    json.dump(logs, file, indent=4)


print("V2 dataset generated successfully!")
print("Total records:", len(logs))
print("Output:", OUTPUT_PATH)

print("\nSeverity distribution:")

for severity in scenarios:

    count = sum(
        log["severity"] == severity
        for log in logs
    )

    print(f"{severity}: {count}")

print("\nUnique base messages:")

for severity, messages in scenarios.items():
    print(f"{severity}: {len(messages)}")