package com.aegis.aegis_backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aegis.aegis_backend.model.Workspace;
import com.aegis.aegis_backend.respository.WorkspaceRepository;

@Service
public class WorkspaceService {

    private final WorkspaceRepository workspaceRepository;

    public WorkspaceService(WorkspaceRepository workspaceRepository) {
        this.workspaceRepository = workspaceRepository;
    }

    @Transactional
    public Workspace createWorkspace(String name) {
        return findOrCreateWorkspace(name);
    }

    @Transactional
    public Workspace findOrCreateWorkspace(String name) {
        return workspaceRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> workspaceRepository.save(new Workspace(name)));
    }
}
