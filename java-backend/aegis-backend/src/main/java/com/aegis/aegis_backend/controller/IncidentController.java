package com.aegis.aegis_backend.controller;

import com.aegis.aegis_backend.model.Incident;
import com.aegis.aegis_backend.service.IncidentService;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentService incidentService;

    public IncidentController(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    // CREATE INCIDENT
    @PostMapping
    public Incident createIncident(
            @RequestBody Map<String, String> request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Incident request cannot be empty"
            );
        }

        return incidentService.createIncident(
                request.get("application"),
                request.get("title"),
                request.get("description"),
                request.get("severity")
        );
    }

    // PAGINATED INCIDENT RETRIEVAL
    @GetMapping
    public List<Incident> getAllIncidents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        if (page < 0 || size < 1 || size > 200) {
            throw new IllegalArgumentException(
                    "Page must be non-negative and size must be between 1 and 200"
            );
        }

        return incidentService.getIncidents(
                PageRequest.of(
                        page,
                        size,
                        Sort.by(
                                Sort.Direction.DESC,
                                "createdAt"
                        )
                )
        ).getContent();
    }
    // GET TOTAL INCIDENT COUNT
@GetMapping("/count")
public Map<String, Long> getTotalIncidentCount() {
    return Map.of(
            "total",
            incidentService.countAllIncidents()
    );
}

    // RETRIEVE INCIDENT BY ID
    @GetMapping("/{id}")
    public Incident getIncidentById(@PathVariable Long id) {
        return incidentService.getIncidentById(id);
    }

    // RETRIEVE BY APPLICATION
    @GetMapping("/application/{application}")
    public List<Incident> getIncidentsByApplication(
            @PathVariable String application) {

        return incidentService.getIncidentsByApplication(application);
    }

    // RETRIEVE BY STATUS
    @GetMapping("/status/{status}")
    public List<Incident> getIncidentsByStatus(
            @PathVariable String status) {

        return incidentService.getIncidentsByStatus(status);
    }

    // RETRIEVE BY SEVERITY
    @GetMapping("/severity/{severity}")
    public List<Incident> getIncidentsBySeverity(
            @PathVariable String severity) {

        return incidentService.getIncidentsBySeverity(severity);
    }

    // UPDATE INCIDENT STATUS
    @PatchMapping("/{id}/status")
    public Incident updateIncidentStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Status request cannot be empty"
            );
        }

        return incidentService.updateIncidentStatus(
                id,
                request.get("status")
        );
    }

    // INVESTIGATE INCIDENT USING AI
    @PostMapping("/{id}/investigate")
    public Incident investigateIncident(@PathVariable Long id) {
        return incidentService.investigateIncident(id);
    }
}