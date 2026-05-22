package com.prueba.logsservicio.controller;

import com.prueba.logsservicio.entity.LogEntry;
import com.prueba.logsservicio.service.LogEntryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/logs")
public class LogEntryController {

    private final LogEntryService service;

    public LogEntryController(LogEntryService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<?> save(@Valid @RequestBody LogEntry logEntry) {
        try {
            LogEntry saved = service.save(logEntry);
            return ResponseEntity.status(HttpStatus.CREATED).body(saved);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }
}
