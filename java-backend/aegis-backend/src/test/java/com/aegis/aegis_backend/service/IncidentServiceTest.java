package com.aegis.aegis_backend.service;

import com.aegis.aegis_backend.model.Incident;
import com.aegis.aegis_backend.respository.IncidentRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IncidentServiceTest {

    @Mock
    private IncidentRepository incidentRepository;

    @Mock
    private PythonAiService pythonAiService;

    @InjectMocks
    private IncidentService incidentService;

    // TEST 1: Successfully create an incident
    @Test
    void shouldCreateIncidentSuccessfully() {

        when(incidentRepository
                .findFirstByApplicationIgnoreCaseAndDescriptionIgnoreCaseAndStatusInOrderByCreatedAtDesc(
                        anyString(), anyString(), anyList()))
                .thenReturn(Optional.empty());

        when(incidentRepository.save(any(Incident.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Incident result = incidentService.createIncident(
                " CVR-CampusConnect ",
                "Database Failure",
                "Database connection timeout",
                " high "
        );

        assertNotNull(result);
        assertEquals("CVR-CampusConnect", result.getApplication());
        assertEquals("Database Failure", result.getTitle());
        assertEquals("Database connection timeout", result.getDescription());
        assertEquals("HIGH", result.getSeverity());
        assertEquals("OPEN", result.getStatus());

        verify(incidentRepository).save(any(Incident.class));
    }

    // TEST 2: Prevent duplicate active incidents
    @Test
    void shouldPreventDuplicateIncident() {

        Incident existingIncident = new Incident();
        existingIncident.setApplication("CVR-CampusConnect");
        existingIncident.setDescription("Database connection timeout");
        existingIncident.setSeverity("HIGH");
        existingIncident.setStatus("OPEN");

        when(incidentRepository
                .findFirstByApplicationIgnoreCaseAndDescriptionIgnoreCaseAndStatusInOrderByCreatedAtDesc(
                        anyString(), anyString(), anyList()))
                .thenReturn(Optional.of(existingIncident));

        Incident result = incidentService.createIncident(
                "CVR-CampusConnect",
                "Database Failure",
                "Database connection timeout",
                "HIGH"
        );

        assertSame(existingIncident, result);

        verify(incidentRepository, never()).save(any(Incident.class));
    }

    // TEST 3: Reject invalid severity
    @Test
    void shouldRejectInvalidSeverity() {

        assertThrows(
                IllegalArgumentException.class,
                () -> incidentService.createIncident(
                        "CVR-CampusConnect",
                        "Database Failure",
                        "Database connection timeout",
                        "URGENT"
                )
        );

        verifyNoInteractions(incidentRepository);
    }

    // TEST 4: Reject blank application name
    @Test
    void shouldRejectBlankApplicationName() {

        assertThrows(
                IllegalArgumentException.class,
                () -> incidentService.createIncident(
                        "   ",
                        "Database Failure",
                        "Database connection timeout",
                        "HIGH"
                )
        );

        verifyNoInteractions(incidentRepository);
    }

    // TEST 5: OPEN -> INVESTIGATING
    @Test
    void shouldMoveOpenIncidentToInvestigating() {

        Incident incident = new Incident();
        incident.setStatus("OPEN");

        when(incidentRepository.findById(1L))
                .thenReturn(Optional.of(incident));

        when(incidentRepository.save(any(Incident.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Incident result =
                incidentService.updateIncidentStatus(1L, "INVESTIGATING");

        assertEquals("INVESTIGATING", result.getStatus());
        verify(incidentRepository).save(incident);
    }

    // TEST 6: INVESTIGATING -> RESOLVED
    @Test
    void shouldMoveInvestigatingIncidentToResolved() {

        Incident incident = new Incident();
        incident.setStatus("INVESTIGATING");

        when(incidentRepository.findById(1L))
                .thenReturn(Optional.of(incident));

        when(incidentRepository.save(any(Incident.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Incident result =
                incidentService.updateIncidentStatus(1L, "RESOLVED");

        assertEquals("RESOLVED", result.getStatus());
        verify(incidentRepository).save(incident);
    }

    // TEST 7: RESOLVED -> CLOSED
    @Test
    void shouldMoveResolvedIncidentToClosed() {

        Incident incident = new Incident();
        incident.setStatus("RESOLVED");

        when(incidentRepository.findById(1L))
                .thenReturn(Optional.of(incident));

        when(incidentRepository.save(any(Incident.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Incident result =
                incidentService.updateIncidentStatus(1L, "CLOSED");

        assertEquals("CLOSED", result.getStatus());
        verify(incidentRepository).save(incident);
    }

    // TEST 8: Reject invalid lifecycle transition
    @Test
    void shouldRejectInvalidStatusTransition() {

        Incident incident = new Incident();
        incident.setStatus("OPEN");

        when(incidentRepository.findById(1L))
                .thenReturn(Optional.of(incident));

        assertThrows(
                IllegalArgumentException.class,
                () -> incidentService.updateIncidentStatus(1L, "CLOSED")
        );

        assertEquals("OPEN", incident.getStatus());
        verify(incidentRepository, never()).save(any(Incident.class));
    }
        // TEST 9: Successful AI investigation
    @Test
    void shouldSaveSuccessfulAIInvestigation() {

        Incident incident = new Incident();
        incident.setApplication("CVR-CampusConnect");
        incident.setDescription("Database connection timeout");
        incident.setSeverity("HIGH");
        incident.setStatus("OPEN");

        when(incidentRepository.findById(1L))
                .thenReturn(Optional.of(incident));

        when(pythonAiService.investigateIncident(
                anyString(), anyString(), anyString()))
                .thenReturn(Map.of(
                        "incident_status", "INVESTIGATED",
                        "investigation_type", "GENERATIVE_AI",
                        "agent_report", "Database connection failure identified."
                ));

        when(incidentRepository.save(any(Incident.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Incident result = incidentService.investigateIncident(1L);

        assertEquals("INVESTIGATING", result.getStatus());
        assertEquals(
                "Database connection failure identified.",
                result.getInvestigationReport()
        );
        assertNotNull(result.getInvestigatedAt());

        verify(pythonAiService).investigateIncident(
                "CVR-CampusConnect",
                "Database connection timeout",
                "HIGH"
        );

        verify(incidentRepository, times(1)).save(incident);
    }

    // TEST 10: Reject failed AI investigation
    @Test
    void shouldRejectFailedAIInvestigation() {

        Incident incident = new Incident();
        incident.setApplication("CVR-CampusConnect");
        incident.setDescription("Database connection timeout");
        incident.setSeverity("HIGH");
        incident.setStatus("OPEN");

        when(incidentRepository.findById(1L))
                .thenReturn(Optional.of(incident));

        when(pythonAiService.investigateIncident(
                anyString(), anyString(), anyString()))
                .thenReturn(Map.of("incident_status", "FAILED"));

        assertThrows(
                IllegalStateException.class,
                () -> incidentService.investigateIncident(1L)
        );

        assertEquals("OPEN", incident.getStatus());
        assertNull(incident.getInvestigationReport());
        assertNull(incident.getInvestigatedAt());

        verify(incidentRepository, never()).save(any(Incident.class));
    }

    // TEST 11: Reject empty AI investigation report
    @Test
    void shouldRejectEmptyAIInvestigationReport() {

        Incident incident = new Incident();
        incident.setApplication("CVR-CampusConnect");
        incident.setDescription("Database connection timeout");
        incident.setSeverity("HIGH");
        incident.setStatus("OPEN");

        when(incidentRepository.findById(1L))
                .thenReturn(Optional.of(incident));

        when(pythonAiService.investigateIncident(
                anyString(), anyString(), anyString()))
                .thenReturn(Map.of(
                        "incident_status", "INVESTIGATED",
                        "agent_report", "   "
                ));

        assertThrows(
                IllegalStateException.class,
                () -> incidentService.investigateIncident(1L)
        );

        assertEquals("OPEN", incident.getStatus());
        assertNull(incident.getInvestigationReport());
        assertNull(incident.getInvestigatedAt());

        verify(incidentRepository, never()).save(any(Incident.class));
    }

    // TEST 12: Reject investigation of a closed incident
    @Test
    void shouldRejectInvestigationOfClosedIncident() {

        Incident incident = new Incident();
        incident.setStatus("CLOSED");

        when(incidentRepository.findById(1L))
                .thenReturn(Optional.of(incident));

        assertThrows(
                IllegalArgumentException.class,
                () -> incidentService.investigateIncident(1L)
        );

        verifyNoInteractions(pythonAiService);
        verify(incidentRepository, never()).save(any(Incident.class));
    }


    private Incident reportTestIncident() {

        Incident incident = new Incident();

        incident.setApplication("V4 Test Application");
        incident.setDescription("Database failure description");
        incident.setSeverity("HIGH");
        incident.setStatus("OPEN");

        when(incidentRepository.findById(1L))
                .thenReturn(Optional.of(incident));

        return incident;
    }

    private void mockReport(String type, String report) {

        when(pythonAiService.investigateIncident(
                anyString(), anyString(), anyString()))
                .thenReturn(Map.of(
                        "incident_status", "INVESTIGATED",
                        "investigation_type", type,
                        "agent_report", report
                ));
    }

    private void mockReportSave() {

        when(incidentRepository.save(any(Incident.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void shouldSaveClearlyLabelledFallbackReport() {

        Incident incident = reportTestIncident();

        mockReport("RULE_BASED_FALLBACK", "Preliminary findings");
        mockReportSave();

        Incident result = incidentService.investigateIncident(1L);

        assertEquals("INVESTIGATING", result.getStatus());

        assertTrue(result.getInvestigationReport()
                .contains("RULE-BASED FALLBACK REPORT"));

        assertTrue(result.getInvestigationReport()
                .contains("Preliminary findings"));

        assertNotNull(result.getInvestigatedAt());
        assertEquals("HIGH", result.getSeverity());

        verify(incidentRepository).save(incident);
    }

    @Test
    void shouldPreserveExistingReportDuringFallback() {

        Incident incident = reportTestIncident();

        incident.setStatus("INVESTIGATING");
        incident.setInvestigationReport("Existing AI report");

        var previousTime = java.time.LocalDateTime.of(
                2026, 12, 1, 10, 0
        );

        incident.setInvestigatedAt(previousTime);

        mockReport("RULE_BASED_FALLBACK", "Fallback findings");

        assertThrows(
                IllegalStateException.class,
                () -> incidentService.investigateIncident(1L)
        );

        assertEquals("Existing AI report",
                incident.getInvestigationReport());

        assertEquals(previousTime, incident.getInvestigatedAt());
        assertEquals("INVESTIGATING", incident.getStatus());
        assertEquals("HIGH", incident.getSeverity());

        verify(incidentRepository, never())
                .save(any(Incident.class));
    }

    @Test
    void shouldUpgradeFallbackToGenerativeReport() {

        Incident incident = reportTestIncident();

        incident.setStatus("INVESTIGATING");

        incident.setInvestigationReport(
                "RULE-BASED FALLBACK REPORT"
        );

        mockReport("GENERATIVE_AI", "New Gemini report");
        mockReportSave();

        Incident result = incidentService.investigateIncident(1L);

        assertEquals("New Gemini report",
                result.getInvestigationReport());

        assertEquals("HIGH", result.getSeverity());
        assertNotNull(result.getInvestigatedAt());

        verify(incidentRepository).save(incident);
    }

    @Test
    void shouldRejectUnknownInvestigationType() {

        Incident incident = reportTestIncident();

        mockReport("UNKNOWN", "Unverified report");

        assertThrows(
                IllegalStateException.class,
                () -> incidentService.investigateIncident(1L)
        );

        assertEquals("OPEN", incident.getStatus());
        assertNull(incident.getInvestigationReport());

        verify(incidentRepository, never())
                .save(any(Incident.class));
    }

    @Test
    void shouldPreserveReportWhenProviderThrowsException() {

        Incident incident = reportTestIncident();

        incident.setStatus("INVESTIGATING");
        incident.setInvestigationReport("Original AI report");

        var previousTime = java.time.LocalDateTime.of(
                2026, 12, 1, 10, 0
        );

        incident.setInvestigatedAt(previousTime);

        when(pythonAiService.investigateIncident(
                anyString(), anyString(), anyString()))
                .thenThrow(new IllegalStateException(
                        "Provider unavailable"
                ));

        assertThrows(
                IllegalStateException.class,
                () -> incidentService.investigateIncident(1L)
        );

        assertEquals("Original AI report",
                incident.getInvestigationReport());

        assertEquals(previousTime, incident.getInvestigatedAt());
        assertEquals("INVESTIGATING", incident.getStatus());

        verify(incidentRepository, never())
                .save(any(Incident.class));
    }

    @Test
    void shouldPrioritizeOriginalErrorMessage() {

        Incident incident = reportTestIncident();

        incident.setErrorMessage("Original database timeout");

        mockReport("GENERATIVE_AI", "Investigation findings");
        mockReportSave();

        incidentService.investigateIncident(1L);

        verify(pythonAiService).investigateIncident(
                "V4 Test Application",
                "Original database timeout",
                "HIGH"
        );
    }

    @Test
    void shouldPreserveReportWhenResponseIsInvalid() {

        Incident incident = reportTestIncident();

        incident.setStatus("INVESTIGATING");
        incident.setInvestigationReport("Existing valid report");

        mockReport("GENERATIVE_AI", "   ");

        assertThrows(
                IllegalStateException.class,
                () -> incidentService.investigateIncident(1L)
        );

        assertEquals("Existing valid report",
                incident.getInvestigationReport());

        assertEquals("INVESTIGATING", incident.getStatus());

        verify(incidentRepository, never())
                .save(any(Incident.class));
    }

    @Test
    void shouldReplaceReportAfterSuccessfulReinvestigation() {

        Incident incident = reportTestIncident();

        incident.setStatus("INVESTIGATING");
        incident.setInvestigationReport("Old AI report");

        var previousTime = java.time.LocalDateTime.of(
                2026, 12, 1, 10, 0
        );

        incident.setInvestigatedAt(previousTime);

        mockReport("GENERATIVE_AI", "Updated AI report");
        mockReportSave();

        Incident result = incidentService.investigateIncident(1L);

        assertEquals("Updated AI report",
                result.getInvestigationReport());

        assertTrue(result.getInvestigatedAt()
                .isAfter(previousTime));

        assertEquals("HIGH", result.getSeverity());

        verify(incidentRepository).save(incident);
    }


}
