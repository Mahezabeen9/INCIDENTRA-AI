<div align="center">

# INCIDENTRA AI

### Intelligent Monitoring. Predictive Insights. Smarter Incident Management.

**An AI-powered application monitoring, failure risk assessment and incident management platform.**

<img src="screenshots/project-banner.png" alt="INCIDENTRA AI - Intelligent Application Monitoring Platform" width="100%" />

<br/>

![React](https://img.shields.io/badge/React-Frontend-61DAFB?style=for-the-badge&logo=react&logoColor=black)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-Backend-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Python](https://img.shields.io/badge/Python-AI_Engine-3776AB?style=for-the-badge&logo=python&logoColor=white)
![FastAPI](https://img.shields.io/badge/FastAPI-AI_Service-009688?style=for-the-badge&logo=fastapi&logoColor=white)

![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Database-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![Scikit Learn](https://img.shields.io/badge/Scikit_Learn-Machine_Learning-F7931E?style=for-the-badge&logo=scikitlearn&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Containerized-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![Render](https://img.shields.io/badge/Render-Cloud_Deployment-46E3B7?style=for-the-badge&logo=render&logoColor=black)

<br/>

[![Live Platform](https://img.shields.io/badge/Explore-Live_Platform-6366F1?style=for-the-badge)](https://incidentra-frontend.onrender.com/)
[![CampusConnect](https://img.shields.io/badge/Explore-CampusConnect-0891B2?style=for-the-badge)](https://campusconnect-frontend-pmzs.onrender.com/)

</div>

---

## Overview

**INCIDENTRA AI** is an intelligent observability and incident management platform that brings application monitoring, machine learning and generative AI into a unified operational environment.

Modern applications generate large volumes of operational logs. Identifying abnormal behaviour, understanding failure risks and investigating incidents manually can become increasingly difficult as applications grow.

INCIDENTRA AI addresses this challenge by transforming application logs into actionable monitoring insights, anomaly alerts, failure risk assessments and structured incident investigations.

The platform combines a React frontend, Java Spring Boot backend, Python AI service and PostgreSQL database through a containerized multi-service architecture.

## Core Capabilities

| Capability | Description |
|---|---|
| Command Center | Centralized application activity, system health and incident visibility. |
| Application Registry | Discover and manage monitored applications. |
| Live Log Monitoring | Inspect, filter and export application log events. |
| Anomaly Detection | Identify unusual application behaviour using Isolation Forest and detection rules. |
| Failure Prediction | Assess potential failure risks using observed application activity. |
| Severity Classification | Classify application errors into LOW, MEDIUM, HIGH and CRITICAL levels. |
| Automatic Incidents | Generate incidents from qualifying application anomalies. |
| Manual Incidents | Create and manage incidents through the dashboard. |
| Incident Deduplication | Reduce repeated active incidents associated with the same detected issue. |
| Severity Escalation | Escalate qualifying incidents when their severity increases. |
| AI Investigation | Generate structured incident analysis and recommended actions. |
| Incident Lifecycle | Track incidents from OPEN through INVESTIGATING, RESOLVED and CLOSED. |
| Analytics | Explore application activity, error trends and incident distributions. |
| Workspace Management | Organize applications and monitoring data within authorized workspaces. |
| Application Integration | Receive application telemetry through API-key-based log ingestion. |

## Product Showcase

### Command Center

A centralized operational dashboard providing visibility into application activity, monitoring services and incidents.

<img src="screenshots/overview.png" alt="INCIDENTRA AI command center and monitoring dashboard" width="100%" />

### Application Registry and Live Monitoring

Manage monitored applications and inspect application-generated log events.

<table>
<tr>
<td width="50%"><b>Application Registry</b></td>
<td width="50%"><b>Live Log Monitoring</b></td>
</tr>
<tr>
<td><img src="screenshots/applications.png" alt="Application registry" /></td>
<td><img src="screenshots/live-logs.png" alt="Live application logs" /></td>
</tr>
</table>

### Predictive Intelligence

Identify unusual application behaviour and assess operational failure risks.

<table>
<tr>
<td width="50%"><b>Anomaly Detection</b></td>
<td width="50%"><b>Failure Prediction</b></td>
</tr>
<tr>
<td><img src="screenshots/anomalies.png" alt="Machine learning anomaly detection" /></td>
<td><img src="screenshots/predictions.png" alt="Application failure risk assessment" /></td>
</tr>
</table>

### AI-Assisted Incident Investigation

Structured investigation reports help users understand possible causes, application impact and recommended corrective actions.

<img src="screenshots/investigation.png" alt="AI-assisted incident investigation report" width="100%" />

## System Architecture

```mermaid
flowchart LR
    U["Platform Users"] --> F["React Dashboard"]
    A["Connected Applications"] -->|"API Key + Logs"| B["Spring Boot Backend"]
    F -->|"REST API + JWT"| B
    B <-->|"Data Persistence"| D[("PostgreSQL")]
    B <-->|"AI Requests"| P["Python FastAPI Service"]
    P --> M["Machine Learning Engine"]
    P --> G["Gemini AI"]
    P --> R["Rule-Based Fallback"]
    M --> I["Anomaly and Severity Analysis"]
```

| Component | Responsibility |
|---|---|
| React Frontend | Monitoring dashboards, analytics and incident operations. |
| Java Backend | Authentication, application APIs, telemetry ingestion and incident management. |
| Python AI Service | Machine learning, failure risk assessment and AI-assisted investigation. |
| PostgreSQL | Persistent storage for users, workspaces, applications, logs and incidents. |
| Docker | Containerized execution of application services. |

## Intelligent Monitoring Pipeline

```mermaid
flowchart TD
    A["Application Generates Logs"] --> B["Authenticated Telemetry Ingestion"]
    B --> C["Store Application Logs"]
    C --> D["Anomaly Analysis"]
    D --> E{"Qualifying Anomaly?"}
    E -->|"No"| F["Continue Monitoring"]
    E -->|"Yes"| G["Incident Deduplication"]
    G --> H["Create or Escalate Incident"]
    H --> I["Incident Dashboard"]
    I --> J["AI-Assisted Investigation"]
    J --> K["Corrective and Preventive Recommendations"]
    K --> L["Incident Lifecycle Management"]
```

## AI and Machine Learning

### Hybrid Anomaly Detection

INCIDENTRA AI combines machine learning-based anomaly detection with operational detection rules.

- Isolation Forest for identifying unusual log patterns.
- TF-IDF-based representation of log messages.
- Rule-based detection of repeated application failures.
- Risk categorization and operational recommendations.

### Failure Risk Assessment

The prediction service evaluates observed application activity and failure events to estimate operational risk.

Its outputs include application health indicators, failure rates and risk levels.

These indicators support operational decision-making rather than guaranteeing future failure predictions.

### Intelligent Severity Classification

A supervised LinearSVC classifier categorizes application errors into four severity levels.

| Severity | Interpretation |
|---|---|
| LOW | Minor operational events. |
| MEDIUM | Issues requiring attention. |
| HIGH | Significant application problems. |
| CRITICAL | Potentially severe operational disruption. |

### Generative AI Investigation

The investigation service integrates Gemini-based analysis with a rule-based fallback mechanism.

Investigation reports can include:

- Incident summaries and observations.
- Possible root causes.
- Potential application impact.
- Recommended corrective actions.
- Preventive measures.

AI-generated findings are advisory and require human verification.

## Automated Incident Management

INCIDENTRA AI connects anomaly analysis with incident operations.

Qualifying anomalies can trigger automatic incident creation. Duplicate active incidents are checked, and qualifying severity changes can escalate existing incidents.

Users can also create incidents manually and manage their lifecycle through the dashboard.

```mermaid
stateDiagram-v2
    [*] --> OPEN
    OPEN --> INVESTIGATING
    INVESTIGATING --> RESOLVED
    RESOLVED --> CLOSED
    CLOSED --> [*]
```

## Application Integration

Applications can send operational log events to INCIDENTRA AI through its telemetry ingestion API.

The platform includes workspace-scoped application management and API-key-based ingestion.

### CampusConnect Integration

CampusConnect serves as a demonstration application for the monitoring workflow.

It illustrates how application-generated events can be transmitted to INCIDENTRA AI for monitoring, anomaly analysis and incident operations.

[Explore CampusConnect](https://campusconnect-frontend-pmzs.onrender.com/)

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React, Vite |
| User Interface | Tailwind CSS, Framer Motion |
| Data Visualization | Recharts |
| Backend | Java, Spring Boot |
| Security | Spring Security, JWT, API Keys |
| AI Service | Python, FastAPI |
| Machine Learning | Scikit-learn, Isolation Forest, LinearSVC, TF-IDF |
| Generative AI | Gemini API, Rule-Based Fallback |
| Database | PostgreSQL |
| Containerization | Docker, Docker Compose |
| Reverse Proxy | Nginx |
| Cloud Hosting | Render |
| Version Control | Git, GitHub |

## Security Architecture

The platform incorporates:

- JWT-based user authentication.
- Role-based API authorization.
- Workspace-scoped application and incident access.
- API-key-based telemetry ingestion.
- Backend request validation.
- Environment-based configuration for sensitive credentials.

These controls are implemented application security mechanisms, not a claim of independent security certification.

## API Overview

### Backend Services

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/health` | Backend health status |
| POST | `/api/auth/login` | User authentication |
| POST | `/api/auth/register` | Account registration |
| POST | `/api/ingest/logs` | Application telemetry ingestion |
| GET | `/api/logs` | Retrieve administrative log records |
| GET | `/api/incidents` | Retrieve administrative incident records |
| GET | `/api/workspace/logs` | Workspace log records |
| GET | `/api/workspace/incidents` | Workspace incidents |
| POST | `/api/workspace/incidents` | Create a workspace incident |
| PATCH | `/api/workspace/incidents/{id}/status` | Update incident status |
| POST | `/api/workspace/incidents/{id}/investigate` | Investigate an incident |

### Python AI Services

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/health` | AI service health |
| POST | `/analyze` | Anomaly analysis |
| POST | `/predict/{application}` | Application failure risk assessment |

Protected endpoints require the appropriate authentication and authorization.

## Repository Structure

```text
INCIDENTRA-AI/
|
|-- frontend/                # React monitoring dashboard
|-- java-backend/            # Spring Boot application services
|-- python-ai-service/       # AI and machine learning services
|-- college-management-app/  # CampusConnect demonstration
|-- screenshots/             # Product screenshots and banner
|-- docker-compose.yml       # Multi-service orchestration
`-- README.md                # Project documentation
```

## Getting Started

### Prerequisites

- Git
- Docker and Docker Compose
- Required environment configuration
- Gemini API credentials for Gemini-based investigation

### Clone the Repository

```bash
git clone https://github.com/rishireddy0726-dot/INCIDENTRA-AI.git
cd INCIDENTRA-AI
```

### Configure the Environment

Review `docker-compose.yml` and the service configurations before starting the platform.

Configure the required database, authentication, application integration and AI provider environment variables.

Never commit API keys, passwords, JWT secrets or private environment files.

### Start the Platform

```bash
docker compose up -d --build
```

### Verify Running Services

```bash
docker compose ps
```

| Service | Local Address |
|---|---|
| INCIDENTRA Dashboard | http://localhost:5173 |
| Java Backend | http://localhost:8080 |
| Python AI Service | http://localhost:8000 |
| CampusConnect | http://localhost:5174 |
| PostgreSQL | localhost:5432 |

### Health Checks

```bash
curl http://localhost:8080/api/health
curl http://localhost:8000/health
```

## Cloud Deployment

| Component | Deployment |
|---|---|
| INCIDENTRA AI | [Open Platform](https://incidentra-frontend.onrender.com/) |
| Java Backend | [Backend Health](https://incidentra-ai-1.onrender.com/api/health) |
| Python AI Service | [AI Service Health](https://incidentra-ai.onrender.com/health) |
| CampusConnect | [Open Demo Application](https://campusconnect-frontend-pmzs.onrender.com/) |

Services hosted on Render's free tier may experience cold starts.

## Engineering Highlights

- Multi-service application architecture.
- Hybrid rule-based and machine learning anomaly detection.
- Supervised log severity classification.
- Generative AI-assisted incident investigation.
- Automated incident creation, deduplication and escalation.
- Workspace-scoped monitoring operations.
- Containerized local development and cloud deployment.
- Integration between Java, Python and React services.

## Current Limitations

- Machine learning performance requires further validation against diverse real-world application logs.
- Failure risk assessments are not guaranteed forecasts.
- AI-generated investigation findings require human review.
- Gemini availability depends on provider access and configuration.
- Free-tier cloud hosting may introduce startup delays.

## Roadmap

- [ ] Improved severity classification with independent evaluation.
- [ ] Expanded real-world monitoring datasets.
- [ ] Advanced application performance metrics.
- [ ] Enhanced investigation context and knowledge retrieval.
- [ ] Additional application integration options.
- [ ] Configurable alerting and notifications.
- [ ] Expanded analytics and reporting.
- [ ] Further security and production-readiness testing.

## Contributors

INCIDENTRA AI is developed as a collaborative Computer Science and Business Systems engineering project.

| Contributor | Roll Number |
|---|---|
| S. Rishi Reddy | 24B81A3241 |
| Mahezabeen | 24B81A3228 |
| G. Pranathi Mani Priya | 24B81A3234 |

**CVR College of Engineering, Hyderabad**

---

<div align="center">

### INCIDENTRA AI

**Observe. Analyze. Anticipate. Investigate. Resolve.**

Built with Java, Python, React and Artificial Intelligence.

[Explore the Platform](https://incidentra-frontend.onrender.com/) |
[View Repository](https://github.com/rishireddy0726-dot/INCIDENTRA-AI)

</div>
