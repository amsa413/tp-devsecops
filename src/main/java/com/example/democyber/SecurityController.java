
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

        githubClient = RestClient.builder()
                .baseUrl("https://api.github.com")
                .defaultHeader("Accept", "application/vnd.github+json")
                .requestFactory(factory)
                .build();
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
}
