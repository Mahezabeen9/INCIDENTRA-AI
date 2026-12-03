package com.aegis.aegis_backend.controller;

import com.aegis.aegis_backend.model.Log;
import com.aegis.aegis_backend.service.LogService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LogControllerTest {

    @Mock
    private LogService logService;

    @InjectMocks
    private LogController logController;

    @Test
    void shouldCreateLog() {
        Log log = new Log();
        when(logService.createLog(log)).thenReturn(log);

        var response = logController.createLog(log);

        assertEquals(200, response.getStatusCode().value());
        assertSame(log, response.getBody());
        verify(logService).createLog(log);
    }

    @Test
    void shouldReturnPaginatedLogs() {
        List<Log> logs = List.of(new Log(), new Log());
        when(logService.getLogs(any(Pageable.class)))
                .thenReturn(new PageImpl<>(logs));

        var response = logController.getAllLogs(0, 50);

        assertEquals(200, response.getStatusCode().value());
        assertEquals(2, response.getBody().size());
        verify(logService).getLogs(any(Pageable.class));
    }

    @Test
    void shouldRejectNegativePage() {
        assertThrows(
                IllegalArgumentException.class,
                () -> logController.getAllLogs(-1, 50)
        );
        verifyNoInteractions(logService);
    }

    @Test
    void shouldRejectInvalidPageSize() {
        assertThrows(
                IllegalArgumentException.class,
                () -> logController.getAllLogs(0, 201)
        );
        verifyNoInteractions(logService);
    }

    @Test
    void shouldReturnLogById() {
        Log log = new Log();
        when(logService.getLogById(5L)).thenReturn(log);

        var response = logController.getLogById(5L);

        assertSame(log, response.getBody());
        verify(logService).getLogById(5L);
    }

    @Test
    void shouldReturnLogsByLevel() {
        List<Log> logs = List.of(new Log());
        when(logService.getLogsByLevel("ERROR")).thenReturn(logs);

        var response = logController.getLogsByLevel("ERROR");

        assertEquals(logs, response.getBody());
        verify(logService).getLogsByLevel("ERROR");
    }

    @Test
    void shouldReturnApplicationHistory() {
        List<Log> logs = List.of(new Log());
        when(logService.getApplicationHistory("CampusConnect"))
                .thenReturn(logs);

        var response = logController.getApplicationHistory("CampusConnect");

        assertEquals(logs, response.getBody());
        verify(logService).getApplicationHistory("CampusConnect");
    }
}
