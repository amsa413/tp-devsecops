
package com.example.democyber;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

@RestController
public class PipelineController {

    private static final Logger logger =
            LoggerFactory.getLogger(PipelineController.class);

    private final RestClient githubClient;

    public PipelineController() {

        SimpleClientHttpRequestFactory requestFactory =
                new SimpleClientHttpRequestFactory();

        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));

        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://api.github.com")
                .defaultHeader("Accept", "application/vnd.github+json")
                .requestFactory(requestFactory);

        // Authentification GitHub facultative
        String githubToken = System.getenv("GITHUB_TOKEN");

        if (githubToken != null && !githubToken.isBlank()) {
            builder.defaultHeader(
                    "Authorization",
                    "Bearer " + githubToken.trim()
            );
        }

        this.githubClient = builder.build();
    }

    @GetMapping(
            value = "/api/pipeline/status",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public Map<String, String> getPipelineStatus() {

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = githubClient.get()
                    .uri("/repos/amsa413/tp-devsecops/actions/runs"
                            + "?branch=main&per_page=1")
                    .retrieve()
                    .body(Map.class);

            if (response == null) {
                return Map.of("status", "UNAVAILABLE");
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> runs =
                    (List<Map<String, Object>>) response.get("workflow_runs");

            if (runs == null || runs.isEmpty()) {
                return Map.of("status", "UNKNOWN");
            }

            Map<String, Object> lastRun = runs.get(0);

            String status = String.valueOf(lastRun.get("status"));
            Object conclusion = lastRun.get("conclusion");

            if (!"completed".equals(status)) {
                return Map.of("status", "IN_PROGRESS");
            }

            if ("success".equals(conclusion)) {
                return Map.of("status", "SUCCESS");
            }

            return Map.of("status", "FAILED");

        } catch (Exception e) {
            logger.error(
                    "Erreur de verification GitHub Actions : {}",
                    e.getClass().getSimpleName()
            );

            return Map.of("status", "UNAVAILABLE");
        }
    }
}
