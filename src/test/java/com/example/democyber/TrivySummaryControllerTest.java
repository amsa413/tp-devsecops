
package com.example.democyber;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

class TrivySummaryControllerTest {

    private TrivySummaryController controller;
    private RestClient.ResponseSpec responseSpec;

    @BeforeEach
    @SuppressWarnings({"rawtypes", "unchecked"})
    void setUp() {

        controller = new TrivySummaryController();

        RestClient client = mock(RestClient.class);

        RestClient.RequestHeadersUriSpec uriSpec =
                mock(RestClient.RequestHeadersUriSpec.class);

        responseSpec = mock(RestClient.ResponseSpec.class);

        doReturn(uriSpec).when(client).get();

        doReturn(uriSpec)
                .when(uriSpec)
                .uri(anyString());

        doReturn(responseSpec)
                .when(uriSpec)
                .retrieve();

        ReflectionTestUtils.setField(
                controller,
                "trivyClient",
                client
        );
    }

    private void simulerReponse(Map<String, Object> donnees) {
        when(responseSpec.body(Map.class)).thenReturn(donnees);
    }

    @Test
    void resumeAvecZeroVulnerabilite() {

        simulerReponse(Map.of(
                "critical", 0,
                "high", 0,
                "total", 0
        ));

        Map<String, Object> resultat =
                controller.getTrivySummary();

        assertEquals("UP", resultat.get("status"));
        assertEquals(0, resultat.get("critical"));
        assertEquals(0, resultat.get("high"));
        assertEquals(0, resultat.get("total"));
    }

    @Test
    void resumeAvecVulnerabilites() {

        simulerReponse(Map.of(
                "critical", 2,
                "high", 3,
                "total", 5
        ));

        Map<String, Object> resultat =
                controller.getTrivySummary();

        assertEquals("UP", resultat.get("status"));
        assertEquals(2, resultat.get("critical"));
        assertEquals(3, resultat.get("high"));
        assertEquals(5, resultat.get("total"));
    }

    @Test
    void reponseNulle() {

        simulerReponse(null);

        Map<String, Object> resultat =
                controller.getTrivySummary();

        assertEquals("UNAVAILABLE", resultat.get("status"));
    }

    @Test
    void champCriticalAbsent() {

        simulerReponse(Map.of(
                "high", 2,
                "total", 2
        ));

        assertEquals(
                "UNAVAILABLE",
                controller.getTrivySummary().get("status")
        );
    }

    @Test
    void champHighAbsent() {

        simulerReponse(Map.of(
                "critical", 1,
                "total", 1
        ));

        assertEquals(
                "UNAVAILABLE",
                controller.getTrivySummary().get("status")
        );
    }

    @Test
    void champTotalAbsent() {

        simulerReponse(Map.of(
                "critical", 1,
                "high", 2
        ));

        assertEquals(
                "UNAVAILABLE",
                controller.getTrivySummary().get("status")
        );
    }

    @Test
    void valeurCriticalInvalide() {

        simulerReponse(Map.of(
                "critical", "inconnu",
                "high", 0,
                "total", 0
        ));

        assertEquals(
                "UNAVAILABLE",
                controller.getTrivySummary().get("status")
        );
    }

    @Test
    void valeurHighInvalide() {

        simulerReponse(Map.of(
                "critical", 0,
                "high", "erreur",
                "total", 0
        ));

        assertEquals(
                "UNAVAILABLE",
                controller.getTrivySummary().get("status")
        );
    }

    @Test
    void valeurTotalInvalide() {

        simulerReponse(Map.of(
                "critical", 0,
                "high", 0,
                "total", "erreur"
        ));

        assertEquals(
                "UNAVAILABLE",
                controller.getTrivySummary().get("status")
        );
    }

    @Test
    void criticalNegatif() {

        simulerReponse(Map.of(
                "critical", -1,
                "high", 2,
                "total", 1
        ));

        assertEquals(
                "UNAVAILABLE",
                controller.getTrivySummary().get("status")
        );
    }

    @Test
    void highNegatif() {

        simulerReponse(Map.of(
                "critical", 1,
                "high", -1,
                "total", 0
        ));

        assertEquals(
                "UNAVAILABLE",
                controller.getTrivySummary().get("status")
        );
    }

    @Test
    void totalNegatif() {

        simulerReponse(Map.of(
                "critical", 0,
                "high", 0,
                "total", -1
        ));

        assertEquals(
                "UNAVAILABLE",
                controller.getTrivySummary().get("status")
        );
    }

    @Test
    void totalIncoherent() {

        simulerReponse(Map.of(
                "critical", 2,
                "high", 3,
                "total", 10
        ));

        assertEquals(
                "UNAVAILABLE",
                controller.getTrivySummary().get("status")
        );
    }

    @Test
    void erreurReseau() {

        when(responseSpec.body(Map.class))
                .thenThrow(new RuntimeException("Erreur reseau"));

        assertEquals(
                "UNAVAILABLE",
                controller.getTrivySummary().get("status")
        );
    }
}
