package com.aegis.aegis_backend.controller;

import com.aegis.aegis_backend.model.Log;
import com.aegis.aegis_backend.service.LogService;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/logs")
public class LogController {

    private final LogService logService;

    public LogController(LogService logService) {
        this.logService = logService;
    }

    @PostMapping
    public ResponseEntity<Log> createLog(@RequestBody Log log) {
        return ResponseEntity.ok(logService.createLog(log));
    }

    @GetMapping
    public ResponseEntity<List<Log>> getAllLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        if (page < 0 || size < 1 || size > 200) {
            throw new IllegalArgumentException(
                    "Page must be non-negative and size must be between 1 and 200"
            );
        }

        return ResponseEntity.ok(
                logService.getLogs(
                        PageRequest.of(
                                page,
                                size,
                                Sort.by(Sort.Direction.DESC, "timestamp")
                        )
                ).getContent()
        );
    }
        // GET TOTAL LOG COUNT
    @GetMapping("/count")
    public ResponseEntity<Map<String, Long>> getTotalLogCount() {
        return ResponseEntity.ok(
                Map.of("total", logService.countAllLogs())
        );
    }
    @GetMapping("/{id}")
    public ResponseEntity<Log> getLogById(@PathVariable Long id) {
        return ResponseEntity.ok(logService.getLogById(id));
    }

    @GetMapping("/level/{level}")
    public ResponseEntity<List<Log>> getLogsByLevel(
            @PathVariable String level) {
        return ResponseEntity.ok(logService.getLogsByLevel(level));
    }

    @GetMapping("/application/{application}/history")
    public ResponseEntity<List<Log>> getApplicationHistory(
            @PathVariable String application) {
        return ResponseEntity.ok(
                logService.getApplicationHistory(application)
        );
    }
}