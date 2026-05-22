package com.prueba.logsservicio.service;

import com.prueba.logsservicio.entity.LogEntry;
import com.prueba.logsservicio.repository.LogEntryRepository;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;

@Service
public class LogEntryService {

    private final LogEntryRepository repository;

    public LogEntryService(LogEntryRepository repository) {
        this.repository = repository;
    }

    public LogEntry save(LogEntry logEntry) {
        if (logEntry.getTimestamp() != null && logEntry.getTimestamp().isAfter(OffsetDateTime.now())) {
            throw new IllegalArgumentException("timestamp must not be a future date");
        }
        return repository.save(logEntry);
    }
}
