package com.aegis.aegis_backend.respository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.aegis.aegis_backend.model.Workspace;

public interface WorkspaceRepository extends JpaRepository<Workspace, Long> {
    Optional<Workspace> findByNameIgnoreCase(String name);
}
