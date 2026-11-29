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

        try {
            String query =
                    "100 * process_cpu_usage{job=\"spring-boot-cybershield\"}";

            @SuppressWarnings("unchecked")
            Map<String, Object> response = prometheusClient.get()
                    .uri("/api/v1/query?query={query}", query)
                    .retrieve()
                    .body(Map.class);

            if (response == null ||
                    !"success".equals(response.get("status"))) {
                return Map.of("status", "UNAVAILABLE");
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> data =
                    (Map<String, Object>) response.get("data");

            if (data == null) {
                return Map.of("status", "UNAVAILABLE");
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> results =
                    (List<Map<String, Object>>) data.get("result");

            if (results == null || results.isEmpty()) {
                return Map.of("status", "UNKNOWN");
            }

            List<?> value =
                    (List<?>) results.get(0).get("value");

            if (value == null || value.size() < 2) {
                return Map.of("status", "UNKNOWN");
            }

            double cpuPercent =
                    Double.parseDouble(String.valueOf(value.get(1)));

            if (!Double.isFinite(cpuPercent)) {
                return Map.of("status", "UNAVAILABLE");
            }

            return Map.of(
                    "status", "UP",
                    "cpuPercent", cpuPercent
            );

        } catch (Exception e) {
            return Map.of("status", "UNAVAILABLE");
        }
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

        try {
            String query =
                    "sum(jvm_memory_used_bytes{job=\"spring-boot-cybershield\",area=\"heap\"}) / 1024 / 1024";

            @SuppressWarnings("unchecked")
            Map<String, Object> response = prometheusClient.get()
                    .uri("/api/v1/query?query={query}", query)
                    .retrieve()
                    .body(Map.class);

            if (response == null ||
                    !"success".equals(response.get("status"))) {
                return Map.of("status", "UNAVAILABLE");
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> data =
                    (Map<String, Object>) response.get("data");

            if (data == null) {
                return Map.of("status", "UNAVAILABLE");
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> results =
                    (List<Map<String, Object>>) data.get("result");

            if (results == null || results.isEmpty()) {
                return Map.of("status", "UNKNOWN");
            }

            List<?> value =
                    (List<?>) results.get(0).get("value");

            if (value == null || value.size() < 2) {
                return Map.of("status", "UNKNOWN");
            }

            double memoryMiB =
                    Double.parseDouble(String.valueOf(value.get(1)));

            if (!Double.isFinite(memoryMiB)) {
                return Map.of("status", "UNAVAILABLE");
            }

            return Map.of(
                    "status", "UP",
                    "memoryMiB", memoryMiB
            );

        } catch (Exception e) {
            return Map.of("status", "UNAVAILABLE");
        }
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

        try {
            String query =
                    "sum(http_server_requests_seconds_count{job=\"spring-boot-cybershield\"})";

            @SuppressWarnings("unchecked")
            Map<String, Object> response = prometheusClient.get()
                    .uri("/api/v1/query?query={query}", query)
                    .retrieve()
                    .body(Map.class);

            if (response == null ||
                    !"success".equals(response.get("status"))) {
                return Map.of("status", "UNAVAILABLE");
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> data =
                    (Map<String, Object>) response.get("data");

            if (data == null) {
                return Map.of("status", "UNAVAILABLE");
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> results =
                    (List<Map<String, Object>>) data.get("result");

            if (results == null || results.isEmpty()) {
                return Map.of("status", "UNKNOWN");
            }

            List<?> value =
                    (List<?>) results.get(0).get("value");

            if (value == null || value.size() < 2) {
                return Map.of("status", "UNKNOWN");
            }

            double httpRequests =
                    Double.parseDouble(String.valueOf(value.get(1)));

            if (!Double.isFinite(httpRequests) ||
                    httpRequests < 0 ||
                    httpRequests > Long.MAX_VALUE) {
                return Map.of("status", "UNAVAILABLE");
            }

            return Map.of(
                    "status", "UP",
                    "httpRequests", (long) httpRequests
            );

        } catch (Exception e) {
            return Map.of("status", "UNAVAILABLE");
        }
    }
}
