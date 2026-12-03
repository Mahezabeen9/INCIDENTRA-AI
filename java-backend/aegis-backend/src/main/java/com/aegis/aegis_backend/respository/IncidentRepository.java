package com.aegis.aegis_backend.respository;

import com.aegis.aegis_backend.model.Incident;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IncidentRepository extends JpaRepository<Incident, Long> {

    // Find all incidents belonging to an application
    List<Incident> findByApplicationIgnoreCaseOrderByCreatedAtDesc(
            String application
    );

    // Find incidents by their current status
    List<Incident> findByStatusIgnoreCaseOrderByCreatedAtDesc(
            String status
    );

    // Find incidents by severity
    List<Incident> findBySeverityIgnoreCaseOrderByCreatedAtDesc(
            String severity
    );

    // Find all incidents, newest first
    List<Incident> findAllByOrderByCreatedAtDesc();

    // Check for an existing active incident with the same application and description
    Optional<Incident> findFirstByApplicationIgnoreCaseAndDescriptionIgnoreCaseAndStatusInOrderByCreatedAtDesc(
            String application,
            String description,
            List<String> statuses
    );
}