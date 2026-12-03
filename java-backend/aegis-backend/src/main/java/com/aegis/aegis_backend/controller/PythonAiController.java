package com.aegis.aegis_backend.controller;

import com.aegis.aegis_backend.model.Log;
import com.aegis.aegis_backend.model.Incident;
import com.aegis.aegis_backend.service.LogService;
import com.aegis.aegis_backend.service.PythonAiService;
import com.aegis.aegis_backend.service.IncidentService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.LinkedHashMap;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
@RestController
@RequestMapping("/api/ai")
public class PythonAiController {

    private final PythonAiService pythonAiService;
    private final LogService logService;
    private final IncidentService incidentService;

    public PythonAiController(
            PythonAiService pythonAiService,
            LogService logService,
            IncidentService incidentService) {

        this.pythonAiService = pythonAiService;
        this.logService = logService;
        this.incidentService = incidentService;
    }

    @GetMapping("/health")
    public String checkPythonHealth() {
        return pythonAiService.checkPythonHealth();
    }

    // Anomaly detection with automatic incident creation
    @PostMapping("/analyze")
    public Map<String, Object> analyzeLog(@RequestBody Log log) {

        Log savedLog = logService.createLog(log);

        long failureCount =
                logService.countApplicationFailures(
                        savedLog.getApplication()
                );

        Map<String, Object> analysis =
                pythonAiService.analyzeLogStructured(
                        savedLog,
                        failureCount
                );

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("saved_log", savedLog);
        response.put("failure_count", failureCount);
        response.put("ai_analysis", analysis);

        boolean anomaly = Boolean.parseBoolean(
                String.valueOf(analysis.get("anomaly"))
        );

        String riskLevel = String.valueOf(
                analysis.get("risk_level")
        );

        if (anomaly && "HIGH".equalsIgnoreCase(riskLevel)) {

            String reason = String.valueOf(
                    analysis.get("reason")
            );

            String description =
                    reason + " | Log message: " + savedLog.getMessage();

            var existingIncident =
                    incidentService.findActiveDuplicate(
                            savedLog.getApplication(),
                            description
                    );

            if (existingIncident.isPresent()) {

                response.put("incident_created", false);
                response.put(
                        "incident_message",
                        "An active duplicate incident already exists"
                );
                response.put("incident", existingIncident.get());

            } else {

                Incident incident =
                        incidentService.createIncident(
                                savedLog.getApplication(),
                                "High-Risk Application Anomaly",
                                description,
                                riskLevel
                        );

                response.put("incident_created", true);
                response.put(
                        "incident_message",
                        "High-risk incident created automatically"
                );
                response.put("incident", incident);
            }

        } else {

            response.put("incident_created", false);
            response.put(
                    "incident_message",
                    "No high-risk incident creation required"
            );
        }

        return response;
    }

    // ML-based severity classification
    @PostMapping("/classify")
    public Map<String, Object> classifySeverity(
            @RequestBody Map<String, String> request) {

        String application = request.get("application");
        String message = request.get("message");

        if (application == null || application.isBlank()) {
            throw new IllegalArgumentException(
                    "Application name is required"
            );
        }

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Error message is required"
            );
        }

        return pythonAiService.classifySeverity(
                application,
                message
        );
    }

    // Structured failure prediction
    @GetMapping("/predict/{application}")
    public Map<String, Object> predictFailure(
            @PathVariable String application) {

        validateApplication(application);

        long failureCount =
                logService.countAllApplicationFailures(application);

        long totalLogs =
                logService.countTotalLogs(application);

        Map<String, Object> prediction =
                pythonAiService.predictFailure(
                        application,
                        failureCount,
                        totalLogs
                );

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("application", application);
        response.put("failure_count", failureCount);
        response.put("total_logs", totalLogs);
        response.put("prediction", prediction);

        return response;
    }

    // Centralized intelligence report
    @GetMapping("/report/{application}")
    public Map<String, Object> getApplicationReport(
            @PathVariable String application) {

        validateApplication(application);

        long totalLogs =
                logService.countTotalLogs(application);

        long totalFailures =
                logService.countAllApplicationFailures(application);

        long recentFailures =
                logService.countApplicationFailures(application);

        var recentLogs =
                logService.getRecentLogs(application);

        Map<String, Object> prediction =
                pythonAiService.predictFailure(
                        application,
                        totalFailures,
                        totalLogs
                );

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("application", application);
        response.put("total_logs", totalLogs);
        response.put("total_failures", totalFailures);
        response.put("recent_failures_last_two_minutes", recentFailures);
        response.put("recent_logs", recentLogs);
        response.put("failure_prediction", prediction);

        return response;
    }

    private void validateApplication(String application) {

        if (application == null || application.isBlank()) {
            throw new IllegalArgumentException(
                    "Application name is required"
            );
        }
    }

    // Knowledge retrieval
    @PostMapping("/knowledge")
    public String searchKnowledge(
            @RequestBody Map<String, String> request) {

        String question = request.get("question");

        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException(
                    "Question is required"
            );
        }

        return pythonAiService.searchKnowledge(question);
    }

    // Knowledge Assistant
    @PostMapping("/knowledge/answer")
    public String generateKnowledgeAnswer(
            @RequestBody Map<String, String> request) {

        String question = request.get("question");

        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException(
                    "Question is required"
            );
        }

        return pythonAiService.generateKnowledgeAnswer(question);
    }

    // AI-powered incident investigation
   @PostMapping("/investigate")
public ResponseEntity<Map<String, Object>> investigateIncident(
        @RequestBody Map<String, String> request) {

    String application = request.get("application");
    String errorMessage = request.get("error_message");

    String severity = request.getOrDefault(
            "severity",
            "UNKNOWN"
    );

    if (application == null || application.isBlank()) {
        throw new IllegalArgumentException(
                "Application name is required"
        );
    }

    if (errorMessage == null || errorMessage.isBlank()) {
        throw new IllegalArgumentException(
                "Error message is required"
        );
    }

    Map<String, Object> investigationReport =
            pythonAiService.investigateIncident(
                    application,
                    errorMessage,
                    severity
            );

    String pythonStatus = String.valueOf(
            investigationReport.get("incident_status")
    );

    String investigationStatus =
            "INVESTIGATED".equalsIgnoreCase(pythonStatus)
                    ? "COMPLETED"
                    : "FAILED";

    Map<String, Object> response = Map.of(
            "application", application,
            "investigation_status", investigationStatus,
            "investigation_report", investigationReport
    );

    if ("FAILED".equals(investigationStatus)) {
        return ResponseEntity
                .status(HttpStatus.BAD_GATEWAY)
                .body(response);
    }

    return ResponseEntity.ok(response);
}
    // Investigate an existing database incident
    @PostMapping("/investigate/{id}")
    public Map<String, Object> investigateExistingIncident(
            @PathVariable Long id) {

        Incident incident =
                incidentService.investigateIncident(id);

        return Map.of(
                "investigation_status", "COMPLETED",
                "incident", incident,
                "investigation_report",
                incident.getInvestigationReport()
        );
    }
}