
package com.example.democyber;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

class PipelineControllerTest {

    private HttpServer server;
    private PipelineController controller;

    private String responseBody;
    private int httpStatus;

    @BeforeEach
    void preparerServeurGithub() throws IOException {

        responseBody = "{}";
        httpStatus = 200;

        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0
        );

        server.createContext(
                "/repos/amsa413/tp-devsecops/actions/runs",
                exchange -> {

                    byte[] body = responseBody.getBytes(
                            StandardCharsets.UTF_8
                    );

                    exchange.getResponseHeaders().set(
                            "Content-Type", "application/json"
                    );

                    exchange.sendResponseHeaders(
                            httpStatus, body.length
                    );

                    try (var output = exchange.getResponseBody()) {
                        output.write(body);
                    }
                }
        );

        server.start();

        String url = "http://127.0.0.1:"
                + server.getAddress().getPort();

        controller = new PipelineController();

        RestClient clientTest = RestClient.builder()
                .baseUrl(url)
                .build();

        ReflectionTestUtils.setField(
                controller, "githubClient", clientTest
        );
    }

    @AfterEach
    void arreterServeurGithub() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void retourneSUCCESSQuandPipelineReussi() {

        responseBody = """
                {
                  "workflow_runs": [
                    {
                      "status": "completed",
                      "conclusion": "success"
                    }
                  ]
                }
                """;

        Map<String, String> result =
                controller.getPipelineStatus();

        assertEquals("SUCCESS", result.get("status"));
    }

    @Test
    void retourneFAILEDQuandPipelineEchoue() {

        responseBody = """
                {
                  "workflow_runs": [
                    {
                      "status": "completed",
                      "conclusion": "failure"
                    }
                  ]
                }
                """;

        Map<String, String> result =
                controller.getPipelineStatus();

        assertEquals("FAILED", result.get("status"));
    }

    @Test
    void retourneINPROGRESSQuandPipelineEnCours() {

        responseBody = """
                {
                  "workflow_runs": [
                    {
                      "status": "in_progress",
                      "conclusion": null
                    }
                  ]
                }
                """;

        Map<String, String> result =
                controller.getPipelineStatus();

        assertEquals("IN_PROGRESS", result.get("status"));
    }

    @Test
    void retourneUNKNOWNQuandAucunWorkflow() {

        responseBody = """
                {
                  "workflow_runs": []
                }
                """;

        Map<String, String> result =
                controller.getPipelineStatus();

        assertEquals("UNKNOWN", result.get("status"));
    }

    @Test
    void retourneUNAVAILABLEQuandReponseVide() {

        responseBody = "null";

        Map<String, String> result =
                controller.getPipelineStatus();

        assertEquals("UNAVAILABLE", result.get("status"));
    }

    @Test
    void retourneUNAVAILABLEQuandErreurGithub() {

        httpStatus = 500;

        responseBody = """
                {
                  "message": "Internal Server Error"
                }
                """;

        Map<String, String> result =
                controller.getPipelineStatus();

        assertEquals("UNAVAILABLE", result.get("status"));
    }
}
