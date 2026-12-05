package com.aegis.aegis_backend.controller;

import com.aegis.aegis_backend.model.Application;
import com.aegis.aegis_backend.model.Log;
import com.aegis.aegis_backend.service.ApplicationService;
import com.aegis.aegis_backend.service.LogService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ingest")
public class TelemetryController {

    private final ApplicationService applicationService;
    private final LogService logService;

    public TelemetryController(
            ApplicationService applicationService,
            LogService logService) {
        this.applicationService = applicationService;
        this.logService = logService;
    }

    @PostMapping("/logs")
    public ResponseEntity<Log> ingestLog(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestBody Log log) {

        Application application =
                applicationService.findByApiKey(apiKey);

        Log savedLog = logService.createLog(log, application);

        return ResponseEntity.ok(savedLog);
    }
}
