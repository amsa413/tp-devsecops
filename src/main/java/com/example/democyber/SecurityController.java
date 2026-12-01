
package com.example.democyber;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

@RestController
public class SecurityController {

    private static final Logger logger =
            LoggerFactory.getLogger(SecurityController.class);

    private static final Set<String> REQUIRED_CHECKS = Set.of(
            "Scanner les secrets avec Gitleaks",
            "Analyser le code avec SonarCloud",
            "Scanner image Docker avec Trivy"
    );

    private final RestClient githubClient;

    public SecurityController() {
        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(5));


RestClient.Builder builder = RestClient.builder()
        .baseUrl("https://api.github.com")
        .defaultHeader("Accept", "application/vnd.github+json")
        .requestFactory(factory);

// Lire le token depuis une variable d'environnement
String githubToken = System.getenv("GITHUB_TOKEN");

if (githubToken != null && !githubToken.isBlank()) {
    builder.defaultHeader(
            "Authorization",
            "Bearer " + githubToken
    );
}

githubClient = builder.build();

    }

    @GetMapping(
            value = "/api/security/status",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public Map<String, String> getSecurityStatus() {

        try {
            // 1. Recuperer le dernier workflow CI/CD sur main
            @SuppressWarnings("unchecked")
            Map<String, Object> runsResponse = githubClient.get()
                    .uri("/repos/amsa413/tp-devsecops/actions/"
                            + "workflows/ci.yml/runs?branch=main&per_page=1")
                    .retrieve()
                    .body(Map.class);

            if (runsResponse == null) {
                return Map.of("status", "UNAVAILABLE");
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> runs =
                    (List<Map<String, Object>>)
                            runsResponse.get("workflow_runs");

            if (runs == null || runs.isEmpty()) {
                return Map.of("status", "UNKNOWN");
            }

            Map<String, Object> lastRun = runs.get(0);

            if (!"completed".equals(lastRun.get("status"))) {
                return Map.of("status", "IN_PROGRESS");
            }

            Number runId = (Number) lastRun.get("id");

            // 2. Recuperer les jobs du workflow
            @SuppressWarnings("unchecked")
            Map<String, Object> jobsResponse = githubClient.get()
                    .uri(
                            "/repos/amsa413/tp-devsecops/actions/"
                                    + "runs/{id}/jobs?per_page=100",
                            runId.longValue()
                    )
                    .retrieve()
                    .body(Map.class);

            if (jobsResponse == null) {
                return Map.of("status", "UNAVAILABLE");
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> jobs =
                    (List<Map<String, Object>>)
                            jobsResponse.get("jobs");

            if (jobs == null || jobs.isEmpty()) {
                return Map.of("status", "UNKNOWN");
            }

            // 3. Verifier les trois controles obligatoires
            Set<String> successfulChecks = new HashSet<>();
            boolean failedCheck = false;

            for (Map<String, Object> job : jobs) {

                @SuppressWarnings("unchecked")
                List<Map<String, Object>> steps =
                        (List<Map<String, Object>>) job.get("steps");

                if (steps == null) {
                    continue;
                }

                for (Map<String, Object> step : steps) {
                    String name = String.valueOf(step.get("name"));

                    if (!REQUIRED_CHECKS.contains(name)) {
                        continue;
                    }

                    if ("success".equals(step.get("conclusion"))) {
                        successfulChecks.add(name);
                    } else {
                        failedCheck = true;
                    }
                }
            }

            if (failedCheck) {
                return Map.of("status", "CHECKS_FAILED");
            }

            if (successfulChecks.containsAll(REQUIRED_CHECKS)) {
                return Map.of("status", "CHECKS_PASSED");
            }

            return Map.of("status", "UNKNOWN");

        } catch (Exception e) {
            logger.error(
                    "Erreur de verification des controles de securite : {}",
                    e.getClass().getSimpleName()
            );

            return Map.of("status", "UNAVAILABLE");
        }
    }

    @GetMapping(
            value = "/api/security/details",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public Map<String, Object> getSecurityDetails() {

        Map<String, Object> details = new java.util.HashMap<>();

        details.put("gitleaks", "UNKNOWN");
        details.put("trivy", "UNKNOWN");
        details.put("sonarcloud", "UNKNOWN");

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> runsResponse = githubClient.get()
                    .uri("/repos/amsa413/tp-devsecops/actions/"
                            + "workflows/ci.yml/runs?branch=main&per_page=1")
                    .retrieve()
                    .body(Map.class);

            if (runsResponse == null) {
                details.put("status", "UNAVAILABLE");
                return details;
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> runs =
                    (List<Map<String, Object>>)
                            runsResponse.get("workflow_runs");

            if (runs == null || runs.isEmpty()) {
                details.put("status", "UNKNOWN");
                return details;
            }

            Map<String, Object> lastRun = runs.get(0);

            Number runId = (Number) lastRun.get("id");
            details.put("runId", runId.longValue());

            if (!"completed".equals(lastRun.get("status"))) {
                details.put("status", "IN_PROGRESS");
                return details;
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> jobsResponse = githubClient.get()
                    .uri("/repos/amsa413/tp-devsecops/actions/"
                            + "runs/{id}/jobs?per_page=100",
                            runId.longValue())
                    .retrieve()
                    .body(Map.class);

            if (jobsResponse == null) {
                details.put("status", "UNAVAILABLE");
                return details;
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> jobs =
                    (List<Map<String, Object>>)
                            jobsResponse.get("jobs");

            if (jobs == null || jobs.isEmpty()) {
                details.put("status", "UNKNOWN");
                return details;
            }

            for (Map<String, Object> job : jobs) {

                @SuppressWarnings("unchecked")
                List<Map<String, Object>> steps =
                        (List<Map<String, Object>>) job.get("steps");

                if (steps == null) {
                    continue;
                }

                for (Map<String, Object> step : steps) {

                    String name = String.valueOf(step.get("name"));
                    String conclusion =
                            String.valueOf(step.get("conclusion"));

                    String result = switch (conclusion) {
                        case "success" -> "SUCCESS";
                        case "failure" -> "FAILED";
                        default -> "UNKNOWN";
                    };

                    switch (name) {
                        case "Scanner les secrets avec Gitleaks" ->
                                details.put("gitleaks", result);

                        case "Scanner image Docker avec Trivy" ->
                                details.put("trivy", result);

                        case "Analyser le code avec SonarCloud" ->
                                details.put("sonarcloud", result);

                        default -> {
                            // Autre etape du pipeline
                        }
                    }
                }
            }

            boolean allPassed =
                    "SUCCESS".equals(details.get("gitleaks"))
                    && "SUCCESS".equals(details.get("trivy"))
                    && "SUCCESS".equals(details.get("sonarcloud"));

            boolean anyFailed =
                    "FAILED".equals(details.get("gitleaks"))
                    || "FAILED".equals(details.get("trivy"))
                    || "FAILED".equals(details.get("sonarcloud"));

            details.put(
                    "status",
                    allPassed ? "CHECKS_PASSED"
                            : anyFailed ? "CHECKS_FAILED"
                            : "UNKNOWN"
            );

        } catch (Exception e) {

            logger.error(
                    "Erreur de recuperation des details de securite : {}",
                    e.getClass().getSimpleName()
            );

            details.put("status", "UNAVAILABLE");
        }

        return details;
    }

}
