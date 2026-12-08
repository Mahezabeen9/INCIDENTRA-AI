
package com.aegis.aegis_backend.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.aegis.aegis_backend.model.AppUser;
import com.aegis.aegis_backend.model.Application;
import com.aegis.aegis_backend.model.Log;
import com.aegis.aegis_backend.model.Incident;
import com.aegis.aegis_backend.service.IncidentService;
import com.aegis.aegis_backend.respository.AppUserRepository;
import com.aegis.aegis_backend.respository.ApplicationRepository;
import com.aegis.aegis_backend.respository.LogRepository;
import com.aegis.aegis_backend.respository.IncidentRepository;

@RestController
@RequestMapping("/api/workspace")
public class WorkspaceDataController {

    private final AppUserRepository userRepository;
    private final ApplicationRepository applicationRepository;
    private final LogRepository logRepository;
    private final IncidentRepository incidentRepository;
    private final IncidentService incidentService;

    public WorkspaceDataController(
            AppUserRepository userRepository,
            ApplicationRepository applicationRepository,
            LogRepository logRepository,
            IncidentRepository incidentRepository,
            IncidentService incidentService) {
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
        this.logRepository = logRepository;
        this.incidentRepository = incidentRepository;
        this.incidentService = incidentService;
    }

    private Long getWorkspaceId(Jwt jwt) {
        AppUser user = userRepository.findByUsernameIgnoreCase(jwt.getSubject())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getWorkspace() == null) {
            throw new IllegalStateException("Workspace not configured");
        }

        return user.getWorkspace().getId();
    }

    @GetMapping("/logs")
    public List<Log> getLogs(@AuthenticationPrincipal Jwt jwt) {
        return logRepository.findByApplicationEntity_Workspace_IdOrderByTimestampDesc(
                getWorkspaceId(jwt));
    }

    @GetMapping("/incidents")
    public List<Incident> getIncidents(@AuthenticationPrincipal Jwt jwt) {
        return incidentRepository.findByApplicationEntity_Workspace_IdOrderByCreatedAtDesc(
                getWorkspaceId(jwt));
    }

    // Create a new incident inside the authenticated user's workspace.
    @PostMapping("/incidents")
    public ResponseEntity<?> createWorkspaceIncident(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody Map<String, String> request) {

        if (request == null) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Request body is required"));
        }

        String rawApplicationId = request.get("applicationId");
        String title = request.get("title");
        String description = request.get("description");
        String errorMessage = request.get("errorMessage");
        String predictedSeverity = request.get("predictedSeverity");
        String severity = request.get("severity");
        String status = request.get("status");

        if (rawApplicationId == null || rawApplicationId.isBlank()
                || title == null || title.isBlank()
                || description == null || description.isBlank()
                || errorMessage == null || errorMessage.isBlank()
                || severity == null || severity.isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("error",
                            "applicationId, title, description, errorMessage and severity are required"));
        }

        Long applicationId;

        try {
            applicationId = Long.parseLong(rawApplicationId);
        } catch (NumberFormatException ex) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "applicationId must be a valid number"));
        }

        Long workspaceId = getWorkspaceId(jwt);

        Application application = applicationRepository
                .findByIdAndWorkspace_IdAndActiveTrue(
                        applicationId, workspaceId)
                .orElse(null);

        if (application == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                    Map.of("error",
                            "Active application not found in your workspace"));
        }

        try {
            Incident incident = incidentService.createIncident(
                    application.getName(),
                    title,
                    description,
                    errorMessage,
                    predictedSeverity,
                    severity,
                    status,
                    application
            );

            return ResponseEntity.status(HttpStatus.CREATED).body(incident);

        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", ex.getMessage()));
        }
    }

    @PatchMapping("/incidents/{incidentId}/status")
    public ResponseEntity<?> updateIncidentStatus(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long incidentId,
            @RequestBody Map<String, String> request) {

        Long workspaceId = getWorkspaceId(jwt);

        Incident incident = incidentRepository
                .findByIdAndApplicationEntity_Workspace_Id(incidentId, workspaceId)
                .orElseThrow(() -> new IllegalArgumentException("Incident not found"));

        String status = request.get("status");

        if (status == null || !List.of(
                "OPEN", "INVESTIGATING", "RESOLVED", "CLOSED"
        ).contains(status.toUpperCase())) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Invalid incident status"));
        }

        incident.setStatus(status.toUpperCase());
        return ResponseEntity.ok(incidentRepository.save(incident));
    }

    @GetMapping("/logs/count")
    public Map<String, Long> getWorkspaceLogCount(
            @AuthenticationPrincipal Jwt jwt) {
        long count = logRepository
                .findByApplicationEntity_Workspace_IdOrderByTimestampDesc(
                        getWorkspaceId(jwt)).size();
        return Map.of("total", count);
    }

    @GetMapping("/incidents/count")
    public Map<String, Long> getWorkspaceIncidentCount(
            @AuthenticationPrincipal Jwt jwt) {
        long count = incidentRepository
                .findByApplicationEntity_Workspace_IdOrderByCreatedAtDesc(
                        getWorkspaceId(jwt)).size();
        return Map.of("total", count);
    }

    @GetMapping("/incidents/{incidentId}")
    public ResponseEntity<Incident> getWorkspaceIncident(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long incidentId) {
        return incidentRepository
                .findByIdAndApplicationEntity_Workspace_Id(
                        incidentId, getWorkspaceId(jwt))
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/incidents/{incidentId}/investigate")
    public ResponseEntity<?> investigateWorkspaceIncident(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long incidentId) {

        Long workspaceId = getWorkspaceId(jwt);

        Incident incident = incidentRepository
                .findByIdAndApplicationEntity_Workspace_Id(
                        incidentId, workspaceId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Incident not found"));

        String status = incident.getStatus() == null
                ? "OPEN" : incident.getStatus().toUpperCase();

        if (!status.equals("OPEN") && !status.equals("INVESTIGATING")) {
            return ResponseEntity.badRequest().body(
                    Map.of("error",
                            "Only OPEN or INVESTIGATING incidents can be investigated"));
        }

        Incident investigated =
                incidentService.investigateIncident(incidentId);

        return ResponseEntity.ok(Map.of(
                "investigation_status", "COMPLETED",
                "incident", investigated,
                "investigation_report",
                        investigated.getInvestigationReport() == null
                                ? "" : investigated.getInvestigationReport()
        ));
    }
}
