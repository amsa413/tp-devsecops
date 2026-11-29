
package com.example.democyber;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

@RestController
public class MetricsController {

    private static final String JOB =
            "spring-boot-cybershield";

    private final RestClient prometheusClient;

    public MetricsController(
            @Value("${monitoring.prometheus.url:http://prometheus:9090}")
            String prometheusUrl) {

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(3));

        this.prometheusClient = RestClient.builder()
                .baseUrl(prometheusUrl)
                .requestFactory(factory)
                .build();
    }

    // ==========================================
    // API 1 : CPU USAGE
    // GET /api/metrics/cpu
    // ==========================================

    @GetMapping(
            value = "/api/metrics/cpu",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public Map<String, Object> getCpuUsage() {

        String query =
                "100 * process_cpu_usage{job=\"" + JOB + "\"}";

        return lireMetriquePrometheus(
                query,
                "cpuPercent",
                false
        );
    }

    // ==========================================
    // API 2 : JVM MEMORY
    // GET /api/metrics/memory
    // ==========================================

    @GetMapping(
            value = "/api/metrics/memory",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public Map<String, Object> getMemoryUsage() {

        String query =
                "sum(jvm_memory_used_bytes{job=\"" + JOB
                + "\",area=\"heap\"}) / 1024 / 1024";

        return lireMetriquePrometheus(
                query,
                "memoryMiB",
                false
        );
    }

    // ==========================================
    // API 3 : HTTP REQUESTS
    // GET /api/metrics/http
    // ==========================================

    @GetMapping(
            value = "/api/metrics/http",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public Map<String, Object> getHttpRequests() {

        String query =
                "sum(http_server_requests_seconds_count{job=\""
                + JOB + "\"})";

        return lireMetriquePrometheus(
                query,
                "httpRequests",
                true
        );
    }

    // ==========================================
    // METHODE COMMUNE : PROMETHEUS
    // ==========================================

    private Map<String, Object> lireMetriquePrometheus(
            String query,
            String nomMetrique,
            boolean valeurEntiere) {

        try {

            // 1. Interroger Prometheus

            @SuppressWarnings("unchecked")
            Map<String, Object> response = prometheusClient.get()
                    .uri("/api/v1/query?query={query}", query)
                    .retrieve()
                    .body(Map.class);

            // 2. Verifier le statut de la reponse

            if (response == null ||
                    !"success".equals(response.get("status"))) {

                return Map.of("status", "UNAVAILABLE");
            }

            // 3. Recuperer les donnees

            Object dataObject = response.get("data");

            if (!(dataObject instanceof Map<?, ?> data)) {
                return Map.of("status", "UNAVAILABLE");
            }

            Object resultsObject = data.get("result");

            if (!(resultsObject instanceof List<?> results)
                    || results.isEmpty()) {

                return Map.of("status", "UNKNOWN");
            }

            // 4. Recuperer la premiere mesure

            Object firstObject = results.get(0);

            if (!(firstObject instanceof Map<?, ?> first)) {
                return Map.of("status", "UNAVAILABLE");
            }

            Object valueObject = first.get("value");

            if (!(valueObject instanceof List<?> value)
                    || value.size() < 2) {

                return Map.of("status", "UNKNOWN");
            }

            // 5. Convertir la valeur Prometheus

            double valeur = Double.parseDouble(
                    String.valueOf(value.get(1))
            );

            if (!Double.isFinite(valeur)) {
                return Map.of("status", "UNAVAILABLE");
            }

            // 6. Cas des compteurs entiers HTTP

            if (valeurEntiere) {

                if (valeur < 0 || valeur > Long.MAX_VALUE) {
                    return Map.of("status", "UNAVAILABLE");
                }

                return Map.of(
                        "status", "UP",
                        nomMetrique, (long) valeur
                );
            }

            // 7. Cas CPU et JVM Memory

            return Map.of(
                    "status", "UP",
                    nomMetrique, valeur
            );

        } catch (Exception e) {

            return Map.of("status", "UNAVAILABLE");
        }
    }
}
