package com.aegis.aegis_backend.service;

import com.aegis.aegis_backend.model.Incident;
import com.aegis.aegis_backend.model.Application;
import com.aegis.aegis_backend.respository.IncidentRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
public class IncidentService {

    private static final List<String> VALID_SEVERITIES =
            List.of("LOW", "MEDIUM", "HIGH", "CRITICAL");

    private static final List<String> VALID_STATUSES =
            List.of("OPEN", "INVESTIGATING", "RESOLVED", "CLOSED");

    private final IncidentRepository incidentRepository;
    private final PythonAiService pythonAiService;

    public IncidentService(
            IncidentRepository incidentRepository,
            PythonAiService pythonAiService) {

        this.incidentRepository = incidentRepository;
        this.pythonAiService = pythonAiService;
    }

    // Backwards-compatible creation method used by existing callers.
    public Incident createIncident(
            String application,
            String title,
            String description,
            String severity,
            Application applicationEntity) {

        return createIncident(
                application, title, description, null, null,
                severity, "OPEN", applicationEntity
        );
    }

    // Create an incident with its original error text, AI suggestion,
    // user-confirmed severity, and selected lifecycle status.
    public Incident createIncident(
            String application,
            String title,
            String description,
            String errorMessage,
            String predictedSeverity,
            String severity,
            String status,
            Application applicationEntity) {

        if (applicationEntity == null || !applicationEntity.isActive()) {
            throw new IllegalArgumentException("Invalid or inactive application");
        }
        validateLength(application, "Application name", 150);
        validateLength(title, "Incident title", 255);
        validateLength(description, "Incident description", 3000);
        if (errorMessage != null && !errorMessage.isBlank()) {
            validateLength(errorMessage, "Error message", 5000);
        }
        validateLength(severity, "Incident severity", 20);

        Incident incident = new Incident();
        incident.setApplication(applicationEntity.getName());
        incident.setApplicationEntity(applicationEntity);
        incident.setTitle(title.trim());
        incident.setDescription(description.trim());
        incident.setErrorMessage(
                errorMessage == null || errorMessage.isBlank() ? null : errorMessage.trim()
        );

        String normalizedSeverity = severity.trim().toUpperCase(Locale.ROOT);
        if (!VALID_SEVERITIES.contains(normalizedSeverity)) {
            throw new IllegalArgumentException("Invalid incident severity");
        }

        String normalizedPrediction = null;
        if (predictedSeverity != null && !predictedSeverity.isBlank()) {
            normalizedPrediction = predictedSeverity.trim().toUpperCase(Locale.ROOT);
            if (!VALID_SEVERITIES.contains(normalizedPrediction)) {
                throw new IllegalArgumentException("Invalid predicted severity");
            }
        }

        String normalizedStatus = "OPEN";
        if (status != null && !status.isBlank()
                && !"OPEN".equalsIgnoreCase(status.trim())) {
            throw new IllegalArgumentException(
                    "New incidents must start with OPEN status");
        }

        incident.setPredictedSeverity(normalizedPrediction);
        incident.setSeverity(normalizedSeverity);
        incident.setStatus(normalizedStatus);

        return incidentRepository.save(incident);
    }

    // CREATE INCIDENT WITH DUPLICATE DETECTION
    public Incident createIncident(
            String application,
            String title,
            String description,
            String severity) {

        validateLength(application, "Application name", 150);
        validateLength(title, "Incident title", 255);
        validateLength(description, "Incident description", 3000);
        validateLength(severity, "Incident severity", 20);

        String normalizedApplication = application.trim();
        String normalizedDescription = description.trim();

        String normalizedSeverity =
                severity.trim().toUpperCase(Locale.ROOT);

        if (!VALID_SEVERITIES.contains(normalizedSeverity)) {
            throw new IllegalArgumentException(
                    "Invalid severity. Use LOW, MEDIUM, HIGH or CRITICAL"
            );
        }

        Optional<Incident> existingIncident =
                findActiveDuplicate(
                        normalizedApplication,
                        normalizedDescription
                );

        if (existingIncident.isPresent()) {
            return existingIncident.get();
        }

        Incident incident = new Incident();

        incident.setApplication(normalizedApplication);
        incident.setTitle(title.trim());
        incident.setDescription(normalizedDescription);
        incident.setSeverity(normalizedSeverity);
        incident.setStatus("OPEN");

        return incidentRepository.save(incident);
    }

    // FIND ACTIVE DUPLICATE
    public Optional<Incident> findActiveDuplicate(
            String application,
            String description) {

        validateLength(application, "Application name", 150);
        validateLength(description, "Incident description", 3000);

        return incidentRepository
                .findFirstByApplicationIgnoreCaseAndDescriptionIgnoreCaseAndStatusInOrderByCreatedAtDesc(
                        application.trim(),
                        description.trim(),
                        List.of("OPEN", "INVESTIGATING")
                );
    }

    // PAGINATED INCIDENT RETRIEVAL
    public Page<Incident> getIncidents(Pageable pageable) {

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "Pagination information is required"
            );
        }

        return incidentRepository.findAll(pageable);
    }

    // RETRIEVE ALL INCIDENTS
    public List<Incident> getAllIncidents() {
        return incidentRepository.findAllByOrderByCreatedAtDesc();
    }
    // COUNT ALL INCIDENTS IN DATABASE
public long countAllIncidents() {
    return incidentRepository.count();
}

    // RETRIEVE INCIDENT BY ID
    public Incident getIncidentById(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Invalid incident ID");
        }

        return incidentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Incident not found with ID: " + id
                ));
    }

    // RETRIEVE BY APPLICATION
    public List<Incident> getIncidentsByApplication(String application) {

        validateLength(application, "Application name", 150);

        return incidentRepository
                .findByApplicationIgnoreCaseOrderByCreatedAtDesc(
                        application.trim()
                );
    }

    // RETRIEVE BY STATUS
    public List<Incident> getIncidentsByStatus(String status) {

        validateRequired(status, "Incident status");

        String normalizedStatus =
                status.trim().toUpperCase(Locale.ROOT);

        if (!VALID_STATUSES.contains(normalizedStatus)) {
            throw new IllegalArgumentException("Invalid incident status");
        }

        return incidentRepository
                .findByStatusIgnoreCaseOrderByCreatedAtDesc(
                        normalizedStatus
                );
    }

    // RETRIEVE BY SEVERITY
    public List<Incident> getIncidentsBySeverity(String severity) {

        validateRequired(severity, "Incident severity");

        String normalizedSeverity =
                severity.trim().toUpperCase(Locale.ROOT);

        if (!VALID_SEVERITIES.contains(normalizedSeverity)) {
            throw new IllegalArgumentException("Invalid incident severity");
        }

        return incidentRepository
                .findBySeverityIgnoreCaseOrderByCreatedAtDesc(
                        normalizedSeverity
                );
    }

    // UPDATE INCIDENT STATUS
    public Incident updateIncidentStatus(Long id, String status) {

        validateRequired(status, "Incident status");

        String normalizedStatus =
                status.trim().toUpperCase(Locale.ROOT);

        if (!VALID_STATUSES.contains(normalizedStatus)) {
            throw new IllegalArgumentException(
                    "Invalid status. Use OPEN, INVESTIGATING, RESOLVED or CLOSED"
            );
        }

        Incident incident = getIncidentById(id);

        String currentStatus = incident.getStatus()
                .toUpperCase(Locale.ROOT);

        boolean validTransition = switch (currentStatus) {
            case "OPEN" ->
                    normalizedStatus.equals("INVESTIGATING");
            case "INVESTIGATING" ->
                    normalizedStatus.equals("RESOLVED");
            case "RESOLVED" ->
                    normalizedStatus.equals("CLOSED");
            default -> false;
        };

        if (!validTransition) {
            throw new IllegalArgumentException(
                    "Invalid incident status transition: "
                            + currentStatus + " to " + normalizedStatus
            );
        }

        incident.setStatus(normalizedStatus);

        return incidentRepository.save(incident);
    }

    // INVESTIGATE INCIDENT USING AI
    public Incident investigateIncident(Long id) {

        Incident incident = getIncidentById(id);

        String currentStatus = incident.getStatus()
                .toUpperCase(Locale.ROOT);

        if (!currentStatus.equals("OPEN")
                && !currentStatus.equals("INVESTIGATING")) {
            throw new IllegalArgumentException(
                    "Only OPEN or INVESTIGATING incidents can be investigated"
            );
        }

        String existingReport = incident.getInvestigationReport();

        boolean hasExistingReport =
                existingReport != null && !existingReport.isBlank();

        String errorMessage = incident.getErrorMessage();

        if (errorMessage == null || errorMessage.isBlank()) {
            errorMessage = incident.getDescription();
        }

        Map<String, Object> aiResponse =
                pythonAiService.investigateIncident(
                        incident.getApplication(),
                        errorMessage,
                        incident.getSeverity()
                );

        if (aiResponse == null
                || !"INVESTIGATED".equalsIgnoreCase(
                        String.valueOf(aiResponse.get("incident_status"))
                )) {
            throw new IllegalStateException("AI investigation failed");
        }

        Object report = aiResponse.get("agent_report");

        if (!(report instanceof String reportText)
                || reportText.isBlank()
                || reportText.length() > 30000) {
            throw new IllegalStateException(
                    "AI investigation report was not generated or is invalid"
            );
        }

        String investigationType = String.valueOf(
                aiResponse.get("investigation_type")
        );

        boolean fallback = "RULE_BASED_FALLBACK"
                .equalsIgnoreCase(investigationType);

        boolean generative = "GENERATIVE_AI"
                .equalsIgnoreCase(investigationType);

        if (!fallback && !generative) {
            throw new IllegalStateException(
                    "Unknown investigation report type"
            );
        }

        // Preserve previously saved reports when the AI provider fails.
        if (fallback && hasExistingReport) {
            throw new IllegalStateException(
                    "AI provider unavailable. Existing investigation report preserved."
            );
        }

        if (fallback) {
            reportText =
                    "> **RULE-BASED FALLBACK REPORT**\n"
                    + "> Generative AI was unavailable. "
                    + "The following findings are preliminary "
                    + "and require verification.\n\n"
                    + reportText;
        }

        // Update incident state only after receiving a valid report.
        incident.setStatus("INVESTIGATING");

        incident.setInvestigationReport(reportText);

        incident.setInvestigatedAt(
                LocalDateTime.now(ZoneOffset.UTC)
        );

        return incidentRepository.save(incident);
    }

    // COMMON VALIDATION
    private void validateRequired(String value, String fieldName) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " is required"
            );
        }
    }

    private void validateLength(
            String value,
            String fieldName,
            int maximumLength) {

        validateRequired(value, fieldName);

        if (value.trim().length() > maximumLength) {
            throw new IllegalArgumentException(
                    fieldName + " cannot exceed "
                            + maximumLength + " characters"
            );
        }
    }
}
