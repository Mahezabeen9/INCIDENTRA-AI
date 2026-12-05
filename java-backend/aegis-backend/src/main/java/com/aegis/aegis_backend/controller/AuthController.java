package com.aegis.aegis_backend.controller;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.*;

import org.springframework.web.server.ResponseStatusException;

import com.aegis.aegis_backend.model.AppUser;
import com.aegis.aegis_backend.service.WorkspaceService;
import com.aegis.aegis_backend.respository.AppUserRepository;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtEncoder jwtEncoder;
    private final PasswordEncoder passwordEncoder;
    private final AppUserRepository userRepository;
    private final WorkspaceService workspaceService;
    private final long ttlMinutes;

    public AuthController(
            AuthenticationManager authenticationManager,
            JwtEncoder jwtEncoder,
            PasswordEncoder passwordEncoder,
            AppUserRepository userRepository,
            WorkspaceService workspaceService,
            @Value("${incidentra.jwt.ttl-minutes:30}") long ttlMinutes) {

        this.authenticationManager = authenticationManager;
        this.jwtEncoder = jwtEncoder;
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
        this.workspaceService = workspaceService;
        this.ttlMinutes = Math.max(5, Math.min(ttlMinutes, 120));
    }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody RegisterRequest request) {

        if (request == null
                || request.username() == null
                || request.email() == null
                || request.password() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "All fields are required.");
        }

        String username = request.username().trim();
        String email = request.email().trim().toLowerCase();
        String password = request.password();

        if (!username.matches("[A-Za-z0-9._-]{3,80}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Username must be 3-80 characters and contain only letters, numbers, dots, underscores or hyphens.");
        }

        if (email.length() > 180
                || !email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Enter a valid email address.");
        }

        int passwordBytes = password.getBytes(StandardCharsets.UTF_8).length;

        if (password.length() < 12 || passwordBytes > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must contain at least 12 characters and be at most 72 bytes.");
        }

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Username is already registered.");
        }

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Email is already registered.");
        }

        AppUser user = new AppUser();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));

        // Public registration can NEVER create an administrator.
        user.setRole("USER");
        user.setWorkspace(workspaceService.createWorkspace(username + " Workspace"));

        try {
            user = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Username or email is already registered.");
        }

        return createAuthResponse(user.getUsername(), user.getRole(), user.getId());
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody LoginRequest request) {

        if (request == null
                || request.username() == null
                || request.password() == null
                || request.username().isBlank()
                || request.username().length() > 120
                || request.password().length() > 256) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid login request.");
        }

        final Authentication authentication;

        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.username().trim(),
                            request.password()
                    )
            );

        } catch (org.springframework.security.core.AuthenticationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid username or password.");
        }

        AppUser user = userRepository.findByUsernameIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User account not found."));

        return createAuthResponse(
                authentication.getName(),
                user.getRole(),
                user.getId()
        );
    }

    private Map<String, Object> createAuthResponse(
            String username, String role, Long userId) {

        Instant now = Instant.now();

        String authority = "ROLE_" + role;

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("incidentra-ai")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(ttlMinutes * 60))
                .subject(username)
                .claim("user_id", userId)
                .claim("roles", List.of(authority))
                .claim("role", role)
                .build();

        String token = jwtEncoder.encode(
                JwtEncoderParameters.from(
                        JwsHeader.with(MacAlgorithm.HS256).build(),
                        claims
                )
        ).getTokenValue();

        return Map.of(
                "access_token", token,
                "token_type", "Bearer",
                "expires_in", ttlMinutes * 60,
                "username", username,
                "user_id", userId,
                "role", role
        );
    }

    public record LoginRequest(String username, String password) {}

    public record RegisterRequest(
            String username,
            String email,
            String password) {}
}
