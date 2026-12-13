package com.aegis.aegis_backend.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import com.aegis.aegis_backend.model.AppUser;
import com.aegis.aegis_backend.model.Workspace;
import com.aegis.aegis_backend.respository.AppUserRepository;

@RestController
@RequestMapping("/api/auth")
public class UserProfileController {

    private final AppUserRepository userRepository;

    public UserProfileController(AppUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/me")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getProfile(@AuthenticationPrincipal Jwt jwt) {

        if (jwt == null) {
            return ResponseEntity.status(401).build();
        }

        AppUser user = userRepository
                .findByUsernameIgnoreCase(jwt.getSubject())
                .orElse(null);

        if (user == null) {
            return ResponseEntity.status(401).build();
        }

        Workspace workspace = user.getWorkspace();

        if (workspace == null) {
            return ResponseEntity.status(409)
                    .body(Map.of("message", "Workspace is not configured"));
        }

        return ResponseEntity.ok(Map.of(
                "username", user.getUsername(),
                "role", user.getRole(),
                "workspaceId", workspace.getId(),
                "workspaceName", workspace.getName()
        ));
    }
}
