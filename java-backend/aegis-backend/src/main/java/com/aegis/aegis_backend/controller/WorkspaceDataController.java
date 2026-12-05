package com.aegis.aegis_backend.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import com.aegis.aegis_backend.model.AppUser;
import com.aegis.aegis_backend.model.Log;
import com.aegis.aegis_backend.model.Incident;
import com.aegis.aegis_backend.respository.AppUserRepository;
import com.aegis.aegis_backend.respository.LogRepository;
import com.aegis.aegis_backend.respository.IncidentRepository;

@RestController
@RequestMapping("/api/workspace")
public class WorkspaceDataController {

    private final AppUserRepository userRepository;
    private final LogRepository logRepository;
    private final IncidentRepository incidentRepository;

    public WorkspaceDataController(
            AppUserRepository userRepository,
            LogRepository logRepository,
            IncidentRepository incidentRepository) {
        this.userRepository = userRepository;
        this.logRepository = logRepository;
        this.incidentRepository = incidentRepository;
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
}
