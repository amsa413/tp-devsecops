
package com.example.democyber;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

class SecurityControllerTest {

    private HttpServer server;
    private SecurityController controller;

    private String runsBody;
    private String jobsBody;
    private int runsHttpStatus;
    private int jobsHttpStatus;

    @BeforeEach
    void preparerServeurGithub() throws IOException {

        runsHttpStatus = 200;
        jobsHttpStatus = 200;

        runsBody = """
                {
                  "workflow_runs": [
                    {"id":42,"status":"completed"}
                  ]
                }
                """;

        jobsBody = jobsAvecResultats(
                "success", "success", "success"
        );

        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0
        );

        server.createContext(
                "/repos/amsa413/tp-devsecops/actions/workflows/ci.yml/runs",
                exchange -> envoyer(
                        exchange, runsBody, runsHttpStatus
                )
        );

        server.createContext(
                "/repos/amsa413/tp-devsecops/actions/runs/42/jobs",
                exchange -> envoyer(
                        exchange, jobsBody, jobsHttpStatus
                )
        );

        server.start();

        String url = "http://127.0.0.1:"
                + server.getAddress().getPort();

        controller = new SecurityController();

        RestClient clientTest = RestClient.builder()
                .baseUrl(url)
                .build();

        ReflectionTestUtils.setField(
                controller, "githubClient", clientTest
        );
    }

    private void envoyer(
            HttpExchange exchange,
            String body,
            int status
    ) throws IOException {

        byte[] content = body.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type", "application/json"
        );

        exchange.sendResponseHeaders(status, content.length);

        try (var output = exchange.getResponseBody()) {
            output.write(content);
        }
    }

    private String jobsAvecResultats(
            String gitleaks,
            String sonar,
            String trivy
    ) {
        return """
                {
                  "jobs": [
                    {
                      "steps": [
                        {
                          "name": "Scanner les secrets avec Gitleaks",
                          "conclusion": "%s"
                        },
                        {
                          "name": "Analyser le code avec SonarCloud",
                          "conclusion": "%s"
                        },
                        {
                          "name": "Scanner image Docker avec Trivy",
                          "conclusion": "%s"
                        }
                      ]
                    }
                  ]
                }
                """.formatted(gitleaks, sonar, trivy);
    }

    private void verifierStatut(String attendu) {

        Map<String, String> resultat =
                controller.getSecurityStatus();

        assertEquals(attendu, resultat.get("status"));
    }

    @AfterEach
    void arreterServeurGithub() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void retourneCHECKSPASSEDQuandTousLesScansReussissent() {
        verifierStatut("CHECKS_PASSED");
    }

    @Test
    void retourneCHECKSFAILEDQuandGitleaksEchoue() {
        jobsBody = jobsAvecResultats(
                "failure", "success", "success"
        );
        verifierStatut("CHECKS_FAILED");
    }

    @Test
    void retourneCHECKSFAILEDQuandSonarCloudEchoue() {
        jobsBody = jobsAvecResultats(
                "success", "failure", "success"
        );
        verifierStatut("CHECKS_FAILED");
    }

    @Test
    void retourneCHECKSFAILEDQuandTrivyEchoue() {
        jobsBody = jobsAvecResultats(
                "success", "success", "failure"
        );
        verifierStatut("CHECKS_FAILED");
    }

    @Test
    void retourneUNKNOWNQuandUnControleManque() {
        jobsBody = """
                {
                  "jobs": [
                    {
                      "steps": [
                        {
                          "name": "Scanner les secrets avec Gitleaks",
                          "conclusion": "success"
                        },
                        {
                          "name": "Analyser le code avec SonarCloud",
                          "conclusion": "success"
                        }
                      ]
                    }
                  ]
                }
                """;

        verifierStatut("UNKNOWN");
    }

    @Test
    void retourneINPROGRESSQuandWorkflowEnCours() {
        runsBody = """
                {
                  "workflow_runs": [
                    {"id":42,"status":"in_progress"}
                  ]
                }
                """;

        verifierStatut("IN_PROGRESS");
    }

    @Test
    void retourneUNKNOWNQuandAucunWorkflow() {
        runsBody = """
                {"workflow_runs":[]}
                """;

        verifierStatut("UNKNOWN");
    }

    @Test
    void retourneUNKNOWNQuandAucunJob() {
        jobsBody = """
                {"jobs":[]}
                """;

        verifierStatut("UNKNOWN");
    }

    @Test
    void retourneUNKNOWNQuandJobSansEtapes() {
        jobsBody = """
                {"jobs":[{"name":"build"}]}
                """;

        verifierStatut("UNKNOWN");
    }

    @Test
    void retourneUNAVAILABLEQuandGithubEchoue() {
        runsHttpStatus = 500;
        runsBody = """
                {"message":"Internal Server Error"}
                """;

        verifierStatut("UNAVAILABLE");
    }

    @Test
    void retourneUNAVAILABLEQuandJobsInaccessibles() {
        jobsHttpStatus = 500;
        jobsBody = """
                {"message":"Internal Server Error"}
                """;

        verifierStatut("UNAVAILABLE");
    }

    @Test
    void retourneDetailsQuandTousLesScansReussissent() {

        Map<String, Object> resultat =
                controller.getSecurityDetails();

        assertEquals("SUCCESS", resultat.get("gitleaks"));
        assertEquals("SUCCESS", resultat.get("trivy"));
        assertEquals("SUCCESS", resultat.get("sonarcloud"));
        assertEquals("CHECKS_PASSED", resultat.get("status"));
        assertEquals(42L, resultat.get("runId"));
    }

    @Test
    void retourneDetailsQuandGitleaksEchoue() {

        jobsBody = jobsAvecResultats(
                "failure", "success", "success"
        );

        Map<String, Object> resultat =
                controller.getSecurityDetails();

        assertEquals("FAILED", resultat.get("gitleaks"));
        assertEquals("SUCCESS", resultat.get("trivy"));
        assertEquals("SUCCESS", resultat.get("sonarcloud"));
        assertEquals("CHECKS_FAILED", resultat.get("status"));
    }

    @Test
    void retourneDetailsQuandWorkflowEstEnCours() {

        runsBody = """
                {
                  "workflow_runs": [
                    {"id":42,"status":"in_progress"}
                  ]
                }
                """;

        Map<String, Object> resultat =
                controller.getSecurityDetails();

        assertEquals("IN_PROGRESS", resultat.get("status"));
        assertEquals("UNKNOWN", resultat.get("gitleaks"));
        assertEquals("UNKNOWN", resultat.get("trivy"));
        assertEquals("UNKNOWN", resultat.get("sonarcloud"));
    }

    @Test
    void retourneDetailsQuandGithubEstIndisponible() {

        runsHttpStatus = 500;

        Map<String, Object> resultat =
                controller.getSecurityDetails();

        assertEquals("UNAVAILABLE", resultat.get("status"));
    }

}
