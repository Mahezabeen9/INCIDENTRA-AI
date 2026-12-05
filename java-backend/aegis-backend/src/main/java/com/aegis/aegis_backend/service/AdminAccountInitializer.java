package com.aegis.aegis_backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.aegis.aegis_backend.model.AppUser;
import com.aegis.aegis_backend.respository.AppUserRepository;

@Component
public class AdminAccountInitializer implements CommandLineRunner {

    private final AppUserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final WorkspaceService workspaceService;
    private final String username;
    private final String password;
    private final String email;

    public AdminAccountInitializer(
            AppUserRepository repository,
            PasswordEncoder passwordEncoder,
            WorkspaceService workspaceService,
            @Value("${incidentra.admin.username}") String username,
            @Value("${incidentra.admin.password}") String password,
            @Value("${incidentra.admin.email:admin@incidentra.local}") String email) {

        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.workspaceService = workspaceService;
        this.username = username;
        this.password = password;
        this.email = email;
    }

    @Override
    public void run(String... args) {

        if (username == null || username.isBlank()
                || password == null || password.length() < 14) {
            throw new IllegalStateException("Invalid administrator configuration.");
        }

        var existing = repository.findByUsernameIgnoreCase(username);

        if (existing.isPresent()) {
            AppUser admin = existing.get();

            if (!"ADMIN".equals(admin.getRole())) {
                throw new IllegalStateException(
                        "Configured administrator username belongs to a non-admin account.");
            }

            if (admin.getWorkspace() == null) {
                admin.setWorkspace(
                        workspaceService.createWorkspace(username + " Workspace"));
                repository.save(admin);
            }

            System.out.println("INCIDENTRA administrator account verified.");
            return;
        }

        var existingByEmail = repository.findByEmailIgnoreCase(email);

        if (existingByEmail.isPresent()) {
            AppUser admin = existingByEmail.get();

            if (!"ADMIN".equals(admin.getRole())) {
                throw new IllegalStateException(
                        "Configured administrator email belongs to a non-admin account.");
            }

            if (!admin.getUsername().equalsIgnoreCase(username)) {
                admin.setUsername(username);
            }

            if (!passwordEncoder.matches(password, admin.getPassword())) {
                admin.setPassword(passwordEncoder.encode(password));
            }

            if (admin.getWorkspace() == null) {
                admin.setWorkspace(
                        workspaceService.createWorkspace(username + " Workspace"));
            }

            repository.save(admin);

            System.out.println("INCIDENTRA administrator credentials synchronized.");
            return;
        }
        AppUser admin = new AppUser();
        admin.setUsername(username);
        admin.setEmail(email);
        admin.setPassword(passwordEncoder.encode(password));
        admin.setRole("ADMIN");
        admin.setWorkspace(
                workspaceService.createWorkspace(username + " Workspace"));

        repository.save(admin);

        System.out.println("INCIDENTRA administrator account initialized.");
    }
}


