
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

class MonitoringControllerTest {

    private HttpServer server;
    private MonitoringController controller;

    private String responseBody;
    private int httpStatus;

    @BeforeEach
    void preparerServeurPrometheus() throws IOException {

        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0
        );

        responseBody = "{}";
        httpStatus = 200;

        server.createContext("/api/v1/query", exchange -> {

            byte[] body = responseBody.getBytes(
                    StandardCharsets.UTF_8
            );

            exchange.getResponseHeaders().set(
                    "Content-Type", "application/json"
            );

            exchange.sendResponseHeaders(httpStatus, body.length);

            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });

        server.start();

        String url = "http://127.0.0.1:"
                + server.getAddress().getPort();

        controller = new MonitoringController(url);
    }

    @AfterEach
    void arreterServeurPrometheus() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void retourneUPQuandApplicationDisponible() {
        responseBody = """
                {
                  "status": "success",
                  "data": {
                    "result": [
                      { "value": [1234567890, "1"] }
                    ]
                  }
                }
                """;

        Map<String, String> result =
                controller.getMonitoringStatus();

        assertEquals("UP", result.get("status"));
    }

    @Test
    void retourneDOWNQuandApplicationIndisponible() {
        responseBody = """
                {
                  "status": "success",
                  "data": {
                    "result": [
                      { "value": [1234567890, "0"] }
                    ]
                  }
                }
                """;

        Map<String, String> result =
                controller.getMonitoringStatus();

        assertEquals("DOWN", result.get("status"));
    }

    @Test
    void retourneUNKNOWNQuandAucuneMetrique() {
        responseBody = """
                {
                  "status": "success",
                  "data": {
                    "result": []
                  }
                }
                """;

        Map<String, String> result =
                controller.getMonitoringStatus();

        assertEquals("UNKNOWN", result.get("status"));
    }

    @Test
    void retourneUNAVAILABLEQuandReponseInvalide() {
        responseBody = """
                {
                  "status": "error"
                }
                """;

        Map<String, String> result =
                controller.getMonitoringStatus();

        assertEquals("UNAVAILABLE", result.get("status"));
    }

    @Test
    void retourneUNAVAILABLEQuandDataAbsent() {
        responseBody = """
                {
                  "status": "success"
                }
                """;

        Map<String, String> result =
                controller.getMonitoringStatus();

        assertEquals("UNAVAILABLE", result.get("status"));
    }

    @Test
    void retourneUNAVAILABLEQuandServeurEnErreur() {
        httpStatus = 500;
        responseBody = """
                { "status": "error" }
                """;

        Map<String, String> result =
                controller.getMonitoringStatus();

        assertEquals("UNAVAILABLE", result.get("status"));
    }
}
