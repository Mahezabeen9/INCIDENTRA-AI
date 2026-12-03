package com.aegis.aegis_backend.respository;

import com.aegis.aegis_backend.model.Log;
import org.springframework.data.jpa.repository.JpaRepository;
 
import java.time.LocalDateTime;
import java.util.List;

public interface LogRepository extends JpaRepository<Log, Long> {

    List<Log> findByLevelIgnoreCase(String level);

    List<Log> findTop10ByApplicationOrderByTimestampDesc(String application);

    // Count all logs for an application
    long countByApplication(String application);

    // Count all ERROR and CRITICAL logs
    long countByApplicationAndLevelIn(
            String application,
            List<String> levels
    );

    // Count failures within a specified time period
    long countByApplicationAndLevelInAndTimestampAfter(
            String application,
            List<String> levels,
            LocalDateTime timestamp
    );
    List<Log> findByApplicationOrderByTimestampDesc(String application);
}