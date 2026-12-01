
package com.example.democyber;

import java.time.Duration;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

@RestController
public class TrivySummaryController {

    private static final Logger logger =
            LoggerFactory.getLogger(TrivySummaryController.class);

    private static final String TRIVY_URL =
            "https://amsa413.github.io/tp-devsecops/trivy-summary.json";

    private final RestClient trivyClient;

    public TrivySummaryController() {
        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(5));

        trivyClient = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    @GetMapping(
            value = "/api/security/trivy-summary",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public Map<String, Object> getTrivySummary() {

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = trivyClient.get()
                    .uri(TRIVY_URL)
                    .retrieve()
                    .body(Map.class);

            if (response == null) {
                return Map.of("status", "UNAVAILABLE");
            }

            Object criticalValue = response.get("critical");
            Object highValue = response.get("high");
            Object totalValue = response.get("total");

            if (!(criticalValue instanceof Integer critical)
                    || !(highValue instanceof Integer high)
                    || !(totalValue instanceof Integer total)) {
                return Map.of("status", "UNAVAILABLE");
            }

            if (critical < 0 || high < 0 || total < 0
                    || (long) critical + high != total) {
                return Map.of("status", "UNAVAILABLE");
            }

            return Map.of(
                    "status", "UP",
                    "critical", critical,
                    "high", high,
                    "total", total
            );

        } catch (Exception e) {
            logger.warn(
                    "Impossible de recuperer le resume Trivy : {}",
                    e.getClass().getSimpleName()
            );

            return Map.of("status", "UNAVAILABLE");
        }
    }
}
