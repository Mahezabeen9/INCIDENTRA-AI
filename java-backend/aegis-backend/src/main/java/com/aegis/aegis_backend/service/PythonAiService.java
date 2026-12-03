package com.aegis.aegis_backend.service;

import com.aegis.aegis_backend.model.Log;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.Set;

@Service
public class PythonAiService {

    private static final int MAX_APPLICATION_LENGTH = 150;
    private static final int MAX_MESSAGE_LENGTH = 5000;
    private static final int MAX_QUESTION_LENGTH = 3000;

    private static final Set<String> VALID_SEVERITIES = Set.of(
            "LOW",
            "MEDIUM",
            "HIGH",
            "CRITICAL"
    );

    private final RestClient restClient;

    public PythonAiService(
            @Value("${python.ai.base-url:http://127.0.0.1:8000}")
            String baseUrl,

            @Value("${python.ai.connect-timeout:3s}")
            Duration connectTimeout,

            @Value("${python.ai.read-timeout:250s}")
            Duration readTimeout) {

        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException(
                    "Python AI base URL cannot be empty"
            );
        }

        if (connectTimeout == null || connectTimeout.isNegative()
                || connectTimeout.isZero()) {
            throw new IllegalArgumentException(
                    "Python AI connect timeout must be positive"
            );
        }

        if (readTimeout == null || readTimeout.isNegative()
                || readTimeout.isZero()) {
            throw new IllegalArgumentException(
                    "Python AI read timeout must be positive"
            );
        }

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(readTimeout);

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    // =================================================
    // INPUT VALIDATION
    // =================================================

    private void validate(
            String value,
            String fieldName,
            int maximumLength) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " cannot be empty"
            );
        }

        if (value.length() > maximumLength) {
            throw new IllegalArgumentException(
                    fieldName + " cannot exceed "
                            + maximumLength + " characters"
            );
        }
    }

    private void validate(
           String value,
           String fieldName) {

       validate(value, fieldName, MAX_MESSAGE_LENGTH);
       }

    private void validateSeverity(String severity) {

        validate(severity, "Severity", 20);

        if (!VALID_SEVERITIES.contains(
                severity.trim().toUpperCase())) {

            throw new IllegalArgumentException(
                    "Invalid severity. Allowed values: "
                            + VALID_SEVERITIES
            );
        }
    }

    private void validateCounts(
            long failureCount,
            long totalLogs) {

        if (failureCount < 0 || totalLogs < 0) {
            throw new IllegalArgumentException(
                    "Log counts cannot be negative"
            );
        }

        if (failureCount > totalLogs) {
            throw new IllegalArgumentException(
                    "Failure count cannot exceed total logs"
            );
        }
    }

    // =================================================
    // RESPONSE VALIDATION
    // =================================================

    private <T> T validateResponse(
            T response,
            String endpoint) {

        if (response == null) {
            throw new IllegalStateException(
                    "Python AI returned an empty response from "
                            + endpoint
            );
        }

        if (response instanceof String text && text.isBlank()) {
            throw new IllegalStateException(
                    "Python AI returned an empty response from "
                            + endpoint
            );
        }

        if (response instanceof Map<?, ?> map && map.isEmpty()) {
            throw new IllegalStateException(
                    "Python AI returned an empty response from "
                            + endpoint
            );
        }

        return response;
    }

    // =================================================
    // HTTP COMMUNICATION
    // =================================================

    private Map<String, Object> postForMap(
            String endpoint,
            Map<String, Object> request) {

        try {

            Map<String, Object> response = restClient.post()
                    .uri(endpoint)
                    .body(request)
                    .retrieve()
                    .body(
                            new ParameterizedTypeReference<
                                    Map<String, Object>>() {}
                    );

            return validateResponse(response, endpoint);

        } catch (RestClientException ex) {

            throw new IllegalStateException(
                    "Python AI communication failed at "
                            + endpoint,
                    ex
            );
        }
    }

    private String postForString(
            String endpoint,
            Map<String, Object> request) {

        try {

            String response = restClient.post()
                    .uri(endpoint)
                    .body(request)
                    .retrieve()
                    .body(String.class);

            return validateResponse(response, endpoint);

        } catch (RestClientException ex) {

            throw new IllegalStateException(
                    "Python AI communication failed at "
                            + endpoint,
                    ex
            );
        }
    }

    // =================================================
    // HEALTH CHECK
    // =================================================

    public String checkPythonHealth() {

        try {

            String response = restClient.get()
                    .uri("/health")
                    .retrieve()
                    .body(String.class);

            return validateResponse(
                    response,
                    "/health"
            );

        } catch (RestClientException ex) {

            throw new IllegalStateException(
                    "Python AI health check failed",
                    ex
            );
        }
    }

    // =================================================
    // ANOMALY DETECTION
    // =================================================

    public String analyzeLog(
            Log log,
            long failureCount) {

        validateLog(log);

        if (failureCount < 0) {
            throw new IllegalArgumentException(
                    "Failure count cannot be negative"
            );
        }

        Map<String, Object> request = Map.of(
                "application", log.getApplication(),
                "level", log.getLevel(),
                "message", log.getMessage(),
                "failure_count", failureCount
        );

        return postForString(
                "/analyze",
                request
        );
    }

    public Map<String, Object> analyzeLogStructured(
            Log log,
            long failureCount) {

        validateLog(log);

        if (failureCount < 0) {
            throw new IllegalArgumentException(
                    "Failure count cannot be negative"
            );
        }

        Map<String, Object> request = Map.of(
                "application", log.getApplication(),
                "level", log.getLevel(),
                "message", log.getMessage(),
                "failure_count", failureCount
        );

        return postForMap(
                "/analyze",
                request
        );
    }

    // =================================================
    // FAILURE RISK ASSESSMENT
    // =================================================

    public Map<String, Object> predictFailure(
            String application,
            long failureCount,
            long totalLogs) {

        validate(
                application,
                "Application",
                MAX_APPLICATION_LENGTH
        );

        validateCounts(
                failureCount,
                totalLogs
        );

        Map<String, Object> request = Map.of(
                "application", application,
                "failure_count", failureCount,
                "total_logs", totalLogs
        );

        return postForMap(
                "/predict",
                request
        );
    }

    // =================================================
    // SEVERITY CLASSIFICATION
    // =================================================

    public Map<String, Object> classifySeverity(
            String application,
            String message) {

        validate(
                application,
                "Application",
                MAX_APPLICATION_LENGTH
        );

        validate(
                message,
                "Message",
                MAX_MESSAGE_LENGTH
        );

        Map<String, Object> request = Map.of(
                "application", application,
                "message", message
        );

        return postForMap(
                "/ml/classify",
                request
        );
    }

    // =================================================
    // KNOWLEDGE RETRIEVAL
    // =================================================

    public String searchKnowledge(String question) {

        validate(
                question,
                "Question",
                MAX_QUESTION_LENGTH
        );

        Map<String, Object> request = Map.of(
                "question", question
        );

        return postForString(
                "/knowledge/search",
                request
        );
    }

    // =================================================
    // KNOWLEDGE ASSISTANT
    // =================================================

    public String generateKnowledgeAnswer(String question) {

        validate(
                question,
                "Question",
                MAX_QUESTION_LENGTH
        );

        Map<String, Object> request = Map.of(
                "question", question
        );

        return postForString(
                "/knowledge/answer",
                request
        );
    }

    // =================================================
    // INCIDENT INVESTIGATION
    // =================================================

    public Map<String, Object> investigateIncident(
            String application,
            String errorMessage,
            String severity) {

        validate(
                application,
                "Application",
                MAX_APPLICATION_LENGTH
        );

        validate(
                errorMessage,
                "Error message",
                MAX_MESSAGE_LENGTH
        );

        validateSeverity(severity);

        Map<String, Object> request = Map.of(
                "application", application,
                "error_message", errorMessage,
                "severity", severity.trim().toUpperCase()
        );

        return postForMap(
                "/agent/investigate",
                request
        );
    }

    // =================================================
    // COMMON LOG VALIDATION
    // =================================================

    private void validateLog(Log log) {

        if (log == null) {
            throw new IllegalArgumentException(
                    "Log cannot be null"
            );
        }

        validate(
                log.getApplication(),
                "Application",
                MAX_APPLICATION_LENGTH
        );

        validate(
                log.getLevel(),
                "Log level",
                20
        );

        validate(
                log.getMessage(),
                "Log message",
                MAX_MESSAGE_LENGTH
        );
    }
}