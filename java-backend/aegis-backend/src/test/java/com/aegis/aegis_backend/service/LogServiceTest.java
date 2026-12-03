package com.aegis.aegis_backend.service;

import com.aegis.aegis_backend.model.Log;
import com.aegis.aegis_backend.respository.LogRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LogServiceTest {

    @Mock
    private LogRepository logRepository;

    @InjectMocks
    private LogService logService;

    @Test
    void shouldCreateLogSuccessfully() {
        Log log = new Log();
        log.setApplication(" CVR-CampusConnect ");
        log.setLevel(" error ");
        log.setMessage("Database connection failed");

        when(logRepository.save(any(Log.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Log result = logService.createLog(log);

        assertNotNull(result);
        assertEquals("CVR-CampusConnect", result.getApplication());
        assertEquals("ERROR", result.getLevel());
        assertEquals("Database connection failed", result.getMessage());
        assertNotNull(result.getTimestamp());

        verify(logRepository).save(log);
    }

    @Test
    void shouldRejectNullLog() {
        assertThrows(
                IllegalArgumentException.class,
                () -> logService.createLog(null)
        );
        verifyNoInteractions(logRepository);
    }

    @Test
    void shouldRejectBlankApplication() {
        Log log = new Log();
        log.setApplication("   ");
        log.setLevel("ERROR");
        log.setMessage("Database failure");

        assertThrows(
                IllegalArgumentException.class,
                () -> logService.createLog(log)
        );
        verifyNoInteractions(logRepository);
    }

    @Test
    void shouldRejectMissingLogLevel() {
        Log log = new Log();
        log.setApplication("CVR-CampusConnect");
        log.setMessage("Database failure");

        assertThrows(
                IllegalArgumentException.class,
                () -> logService.createLog(log)
        );
        verifyNoInteractions(logRepository);
    }

    @Test
    void shouldRejectInvalidLogLevel() {
        Log log = new Log();
        log.setApplication("CVR-CampusConnect");
        log.setLevel("URGENT");
        log.setMessage("Database failure");

        assertThrows(
                IllegalArgumentException.class,
                () -> logService.createLog(log)
        );
        verifyNoInteractions(logRepository);
    }

    @Test
    void shouldRejectMissingLogMessage() {
        Log log = new Log();
        log.setApplication("CVR-CampusConnect");
        log.setLevel("ERROR");

        assertThrows(
                IllegalArgumentException.class,
                () -> logService.createLog(log)
        );
        verifyNoInteractions(logRepository);
    }

    @Test
    void shouldRejectOversizedLogMessage() {
        Log log = new Log();
        log.setApplication("CVR-CampusConnect");
        log.setLevel("ERROR");
        log.setMessage("A".repeat(2001));

        assertThrows(
                IllegalArgumentException.class,
                () -> logService.createLog(log)
        );
        verifyNoInteractions(logRepository);
    }
}
