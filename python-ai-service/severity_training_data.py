import json
import random
from pathlib import Path
from datetime import datetime, timedelta, timezone


OUTPUT_PATH = Path(__file__).with_name("severity_training_logs.json")

random.seed(42)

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
        "User successfully logged into the application",
        "Student profile retrieved successfully",
        "Attendance records loaded successfully",
        "Payment history retrieved successfully",
        "Library search completed successfully",
        "Examination timetable loaded successfully",
        "Database query completed successfully",
        "Application health check passed",
        "New student record created successfully",
        "User session completed normally",
        "Notification delivered successfully",
        "Application service started successfully",
        "Student dashboard loaded successfully",
        "Fee details retrieved successfully",
        "API request completed successfully"
    ],

    "MEDIUM": [
        "Database connection timeout during request",
        "Payment request temporarily failed",
        "Slow response detected from application service",
        "User login attempt failed",
        "Notification delivery delayed",
        "API request returned an unexpected response",
        "Attendance data synchronization delayed",
        "Temporary connection refused by database",
        "File upload failed during processing",
        "External service response exceeded timeout",
        "Payment gateway temporarily unavailable",
        "Multiple unsuccessful login attempts detected",
        "Library search request failed",
        "Database query execution took too long",
        "Network connection interrupted temporarily"
    ],

    "HIGH": [
        "Repeated database connection failures detected",
        "Payment processing service unavailable",
        "Attendance database connection failed repeatedly",
        "Application server experiencing repeated failures",
        "Critical API endpoints returning server errors",
        "Multiple payment transactions failed",
        "Database connection pool exhausted",
        "Authentication service repeatedly unavailable",
        "Examination service failed to process requests",
        "Library database unavailable",
        "Inventory synchronization repeatedly failing",
        "Application memory usage reached dangerous levels",
        "Repeated connection refused errors detected",
        "Student records database query failures increasing",
        "Background processing service stopped unexpectedly"
    ],

    "CRITICAL": [
        "Production application server completely down",
        "Database server unavailable and all requests failing",
        "Unauthorized administrative access detected",
        "Confirmed sensitive student data breach",
        "Payment database corrupted and transactions unavailable",
        "Multiple application services completely offline",
        "Critical security intrusion detected",
        "Production database permanently inaccessible",
        "All authentication requests failing across the system",
        "Major application outage affecting all users",
        "Critical data integrity failure detected",
        "Ransomware activity detected on production server",
        "Payment processing system completely stopped",
        "Student records database suffered catastrophic failure",
        "Unauthorized access to confidential examination records"
    ]
}

contexts = [
    "during normal operating hours",
    "while processing student requests",
    "during peak application traffic",
    "after the latest service restart",
    "while handling concurrent requests",
    "during scheduled background processing",
    "after a configuration update",
    "while communicating with the database",
    "during a user session",
    "while processing an API request"
]

logs = []

start_time = datetime.now(timezone.utc) - timedelta(days=30)

for severity, messages in scenarios.items():

    for message in messages:

        for application in applications:

            for context in contexts:

                timestamp = start_time + timedelta(
                    minutes=len(logs) * 3
                )

                logs.append({
                    "id": len(logs) + 1,
                    "application": application,
                    "level": severity,
                    "message": f"{message} {context}",
                    "timestamp": timestamp.isoformat(),
                    "severity": severity,
                    "source": "SYNTHETIC"
                })


random.shuffle(logs)

for index, log in enumerate(logs, start=1):
    log["id"] = index


with open(OUTPUT_PATH, "w", encoding="utf-8") as file:
    json.dump(logs, file, indent=4)


print("Dataset generated successfully!")
print("Total records:", len(logs))
print("Output:", OUTPUT_PATH)

print("\nSeverity distribution:")

for severity in scenarios:
    count = sum(
        log["severity"] == severity
        for log in logs
    )

    print(f"{severity}: {count}")