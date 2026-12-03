package com.aegis.aegis_backend.controller;

import com.aegis.aegis_backend.model.Incident;
import com.aegis.aegis_backend.service.IncidentService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IncidentControllerTest {

    @Mock
    private IncidentService incidentService;

    @InjectMocks
    private IncidentController incidentController;

    @Test
    void shouldCreateIncident() {
        Incident incident = new Incident();
        Map<String, String> request = Map.of(
                "application", "CampusConnect",
                "title", "Database failure",
                "description", "Database connection timed out",
                "severity", "HIGH"
        );

        when(incidentService.createIncident(
                "CampusConnect",
                "Database failure",
                "Database connection timed out",
                "HIGH"
        )).thenReturn(incident);

        Incident result = incidentController.createIncident(request);

        assertSame(incident, result);
        verify(incidentService).createIncident(
                "CampusConnect",
                "Database failure",
                "Database connection timed out",
                "HIGH"
        );
    }

    @Test
    void shouldRejectNullCreateRequest() {
        assertThrows(
                IllegalArgumentException.class,
                () -> incidentController.createIncident(null)
        );
        verifyNoInteractions(incidentService);
    }

    @Test
    void shouldReturnPaginatedIncidents() {
        List<Incident> incidents = List.of(new Incident(), new Incident());
        when(incidentService.getIncidents(any(Pageable.class)))
                .thenReturn(new PageImpl<>(incidents));

        List<Incident> result = incidentController.getAllIncidents(0, 50);

        assertEquals(2, result.size());
        verify(incidentService).getIncidents(any(Pageable.class));
    }

    @Test
    void shouldRejectInvalidPagination() {
        assertThrows(
                IllegalArgumentException.class,
                () -> incidentController.getAllIncidents(0, 201)
        );
        verifyNoInteractions(incidentService);
    }

    @Test
    void shouldReturnIncidentById() {
        Incident incident = new Incident();
        when(incidentService.getIncidentById(3L)).thenReturn(incident);

        assertSame(incident, incidentController.getIncidentById(3L));
        verify(incidentService).getIncidentById(3L);
    }

    @Test
    void shouldReturnIncidentsByApplication() {
        List<Incident> incidents = List.of(new Incident());
        when(incidentService.getIncidentsByApplication("CampusConnect"))
                .thenReturn(incidents);

        assertEquals(
                incidents,
                incidentController.getIncidentsByApplication("CampusConnect")
        );
        verify(incidentService).getIncidentsByApplication("CampusConnect");
    }

    @Test
    void shouldReturnIncidentsByStatus() {
        List<Incident> incidents = List.of(new Incident());
        when(incidentService.getIncidentsByStatus("OPEN"))
                .thenReturn(incidents);

        assertEquals(incidents, incidentController.getIncidentsByStatus("OPEN"));
        verify(incidentService).getIncidentsByStatus("OPEN");
    }

    @Test
    void shouldReturnIncidentsBySeverity() {
        List<Incident> incidents = List.of(new Incident());
        when(incidentService.getIncidentsBySeverity("HIGH"))
                .thenReturn(incidents);

        assertEquals(incidents, incidentController.getIncidentsBySeverity("HIGH"));
        verify(incidentService).getIncidentsBySeverity("HIGH");
    }

    @Test
    void shouldUpdateIncidentStatus() {
        Incident incident = new Incident();
        when(incidentService.updateIncidentStatus(3L, "INVESTIGATING"))
                .thenReturn(incident);

        Incident result = incidentController.updateIncidentStatus(
                3L,
                Map.of("status", "INVESTIGATING")
        );

        assertSame(incident, result);
        verify(incidentService).updateIncidentStatus(3L, "INVESTIGATING");
    }

    @Test
    void shouldRejectNullStatusRequest() {
        assertThrows(
                IllegalArgumentException.class,
                () -> incidentController.updateIncidentStatus(3L, null)
        );
        verifyNoInteractions(incidentService);
    }

    @Test
    void shouldInvestigateIncident() {
        Incident incident = new Incident();
        when(incidentService.investigateIncident(3L)).thenReturn(incident);

        assertSame(incident, incidentController.investigateIncident(3L));
        verify(incidentService).investigateIncident(3L);
    }
}
