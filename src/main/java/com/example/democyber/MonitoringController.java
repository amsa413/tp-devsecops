
package com.example.democyber;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

@RestController
public class MonitoringController {

    private static final Logger logger =
            LoggerFactory.getLogger(MonitoringController.class);

    private final RestClient prometheusClient;

    public MonitoringController(
            @Value("${monitoring.prometheus.url:http://prometheus:9090}")
            String prometheusUrl) {

        SimpleClientHttpRequestFactory requestFactory =
                new SimpleClientHttpRequestFactory();

        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(3));

        this.prometheusClient = RestClient.builder()
                .baseUrl(prometheusUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @GetMapping(
            value = "/api/monitoring/status",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public Map<String, String> getMonitoringStatus() {

        try {
            @SuppressWarnings("unchecked")

Map<String, Object> response = prometheusClient.get()
        .uri(
                "/api/v1/query?query={query}",
                "up{job=\"spring-boot-cybershield\"}"
        )
        .retrieve()
        .body(Map.class);


            if (response == null ||
                    !"success".equals(response.get("status"))) {
                logger.warn("Reponse Prometheus absente ou invalide");
                return Map.of("status", "UNAVAILABLE");
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> data =
                    (Map<String, Object>) response.get("data");

            if (data == null) {
                logger.warn("Champ data absent dans la reponse Prometheus");
                return Map.of("status", "UNAVAILABLE");
            }

            @SuppressWarnings("unchecked")
            List<Object> results =
                    (List<Object>) data.get("result");

            if (results == null || results.isEmpty()) {
                return Map.of("status", "UNKNOWN");
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> first =
                    (Map<String, Object>) results.get(0);

            List<?> value = (List<?>) first.get("value");

            if (value != null && value.size() >= 2) {

                String metricValue = String.valueOf(value.get(1));

                if ("1".equals(metricValue)) {
                    return Map.of("status", "UP");
                }
            }

            return Map.of("status", "DOWN");

        } catch (Exception e) {
            logger.error(
                    "Echec de la verification du monitoring : {}",
                    e.getClass().getSimpleName()
            );

            return Map.of("status", "UNAVAILABLE");
        }
    }
}
