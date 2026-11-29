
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

class MetricsControllerTest {

    private HttpServer server;
    private MetricsController controller;

    private String responseBody;
    private int httpStatus;

    @BeforeEach
    void preparerPrometheus() throws IOException {

        httpStatus = 200;
        responseBody = "{}";

        server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0
        );

        server.createContext("/api/v1/query", exchange -> {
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
        });

        server.start();

        String url = "http://127.0.0.1:"
                + server.getAddress().getPort();

        controller = new MetricsController(url);
    }

    @AfterEach
    void arreterPrometheus() {
        if (server != null) {
            server.stop(0);
        }
    }

    // ==========================================
    // 1. TESTS CPU USAGE (7)
    // ==========================================

    @Test
    void retourneCpuQuandMetriqueDisponible() {
        responseBody = """
                {
                  "status": "success",
                  "data": {
                    "result": [
                      {"value": [1234567890, "0.0125"]}
                    ]
                  }
                }
                """;

        Map<String, Object> result = controller.getCpuUsage();

        assertEquals("UP", result.get("status"));
        assertEquals(
                0.0125,
                ((Number) result.get("cpuPercent")).doubleValue(),
                0.000001
        );
    }

    @Test
    void retourneUNKNOWNQuandAucuneMetrique() {
        responseBody = """
                {
                  "status": "success",
                  "data": {"result": []}
                }
                """;

        assertEquals(
                "UNKNOWN",
                controller.getCpuUsage().get("status")
        );
    }

    @Test
    void retourneUNAVAILABLEQuandReponseInvalide() {
        responseBody = """
                {"status": "error"}
                """;

        assertEquals(
                "UNAVAILABLE",
                controller.getCpuUsage().get("status")
        );
    }

    @Test
    void retourneUNAVAILABLEQuandDataAbsent() {
        responseBody = """
                {"status": "success"}
                """;

        assertEquals(
                "UNAVAILABLE",
                controller.getCpuUsage().get("status")
        );
    }

    @Test
    void retourneUNKNOWNQuandValeurAbsente() {
        responseBody = """
                {
                  "status": "success",
                  "data": {
                    "result": [{"value": [1234567890]}]
                  }
                }
                """;

        assertEquals(
                "UNKNOWN",
                controller.getCpuUsage().get("status")
        );
    }

    @Test
    void retourneUNAVAILABLEQuandErreurHTTP() {
        httpStatus = 500;
        responseBody = """
                {"status": "error"}
                """;

        assertEquals(
                "UNAVAILABLE",
                controller.getCpuUsage().get("status")
        );
    }

    @Test
    void retourneUNAVAILABLEQuandValeurNonNumerique() {
        responseBody = """
                {
                  "status": "success",
                  "data": {
                    "result": [
                      {"value": [1234567890, "NaN"]}
                    ]
                  }
                }
                """;

        assertEquals(
                "UNAVAILABLE",
                controller.getCpuUsage().get("status")
        );
    }

    // ==========================================
    // 2. TESTS JVM MEMORY (5)
    // ==========================================

    @Test
    void retourneMemoryQuandMetriqueDisponible() {
        responseBody = """
                {
                  "status": "success",
                  "data": {
                    "result": [
                      {"value": [1234567890, "46.20"]}
                    ]
                  }
                }
                """;

        Map<String, Object> result = controller.getMemoryUsage();

        assertEquals("UP", result.get("status"));
        assertEquals(
                46.20,
                ((Number) result.get("memoryMiB")).doubleValue(),
                0.000001
        );
    }

    @Test
    void retourneUNKNOWNQuandMemoryAbsente() {
        responseBody = """
                {
                  "status": "success",
                  "data": {"result": []}
                }
                """;

        assertEquals(
                "UNKNOWN",
                controller.getMemoryUsage().get("status")
        );
    }

    @Test
    void retourneUNAVAILABLEQuandMemoryInvalide() {
        responseBody = """
                {"status": "error"}
                """;

        assertEquals(
                "UNAVAILABLE",
                controller.getMemoryUsage().get("status")
        );
    }

    @Test
    void retourneUNAVAILABLEQuandMemoryNonNumerique() {
        responseBody = """
                {
                  "status": "success",
                  "data": {
                    "result": [
                      {"value": [1234567890, "NaN"]}
                    ]
                  }
                }
                """;

        assertEquals(
                "UNAVAILABLE",
                controller.getMemoryUsage().get("status")
        );
    }

    @Test
    void retourneUNAVAILABLEQuandMemoryErreurHTTP() {
        httpStatus = 500;
        responseBody = """
                {"status": "error"}
                """;

        assertEquals(
                "UNAVAILABLE",
                controller.getMemoryUsage().get("status")
        );
    }

    // ==========================================
    // 3. TESTS HTTP REQUESTS (5)
    // ==========================================

    @Test
    void retourneHttpQuandMetriqueDisponible() {
        responseBody = """
                {
                  "status": "success",
                  "data": {
                    "result": [
                      {"value": [1234567890, "392"]}
                    ]
                  }
                }
                """;

        Map<String, Object> result = controller.getHttpRequests();

        assertEquals("UP", result.get("status"));
        assertEquals(392L, result.get("httpRequests"));
    }

    @Test
    void retourneUNKNOWNQuandHttpAbsent() {
        responseBody = """
                {
                  "status": "success",
                  "data": {"result": []}
                }
                """;

        assertEquals(
                "UNKNOWN",
                controller.getHttpRequests().get("status")
        );
    }

    @Test
    void retourneUNAVAILABLEQuandHttpInvalide() {
        responseBody = """
                {"status": "error"}
                """;

        assertEquals(
                "UNAVAILABLE",
                controller.getHttpRequests().get("status")
        );
    }

    @Test
    void retourneUNAVAILABLEQuandHttpNonNumerique() {
        responseBody = """
                {
                  "status": "success",
                  "data": {
                    "result": [
                      {"value": [1234567890, "NaN"]}
                    ]
                  }
                }
                """;

        assertEquals(
                "UNAVAILABLE",
                controller.getHttpRequests().get("status")
        );
    }

    @Test
    void retourneUNAVAILABLEQuandHttpErreurHTTP() {
        httpStatus = 500;
        responseBody = """
                {"status": "error"}
                """;

        assertEquals(
                "UNAVAILABLE",
                controller.getHttpRequests().get("status")
        );
    }
}
