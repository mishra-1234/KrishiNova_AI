package com.krishinova.backend.service.provider;

import com.krishinova.backend.config.RestClientConfig;
import com.krishinova.backend.dto.response.RiceDiseasePredictionResponse;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.exception.ServiceUnavailableException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PythonFastApiAiClientRiceDiseaseTest {

    private HttpServer server;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    private String startServer(int statusCode, String contentType, String body, long delayMs,
                               AtomicReference<String> capturedRequestBody,
                               AtomicReference<String> capturedPath,
                               AtomicReference<String> capturedContentType) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            byte[] reqBytes = exchange.getRequestBody().readAllBytes();
            if (capturedRequestBody != null) {
                capturedRequestBody.set(new String(reqBytes, StandardCharsets.ISO_8859_1));
            }
            if (capturedPath != null) {
                capturedPath.set(exchange.getRequestURI().getPath());
            }
            if (capturedContentType != null) {
                capturedContentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            }
            if (delayMs > 0) {
                try {
                    Thread.sleep(delayMs);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            }
            byte[] respBytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(statusCode, respBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(respBytes);
            }
        });
        server.start();
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private PythonFastApiAiClient clientFor(String baseUrl, boolean enabled, long readTimeoutMs) {
        RestClientConfig config = new RestClientConfig();
        RestClient external = config.externalRestClient();
        RestClient riceClient = config.riceDiseaseRestClient(2000L, readTimeoutMs);
        return new PythonFastApiAiClient(external, riceClient, false, "", enabled, baseUrl);
    }

    private byte[] sampleJpegBytes() {
        return new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
    }

    @Test
    void predictRiceDisease_forwardsMultipartFileAndParsesPrediction() throws Exception {
        AtomicReference<String> capturedBody = new AtomicReference<>();
        AtomicReference<String> capturedPath = new AtomicReference<>();
        AtomicReference<String> capturedContentType = new AtomicReference<>();
        String json = """
                {
                  "success": true,
                  "predicted_disease": "Leaf Blast",
                  "confidence": 0.9123,
                  "top_3_predictions": [
                    { "disease": "Leaf Blast", "confidence": 0.9123 },
                    { "disease": "Brown Spot", "confidence": 0.0612 },
                    { "disease": "Healthy", "confidence": 0.0155 }
                  ],
                  "model_version": "mobilenetv2-rice-v1",
                  "warning": "Advisory notice from model"
                }
                """;
        String baseUrl = startServer(200, "application/json", json, 0L,
                capturedBody, capturedPath, capturedContentType);

        PythonFastApiAiClient client = clientFor(baseUrl, true, 5000L);
        RiceDiseasePredictionResponse result =
                client.predictRiceDisease(sampleJpegBytes(), "rice_leaf.jpg", "image/jpeg");

        assertEquals("/api/v1/rice-disease/predict", capturedPath.get());
        assertTrue(capturedContentType.get().startsWith("multipart/form-data"));
        assertTrue(capturedBody.get().contains("name=\"file\""));
        assertTrue(capturedBody.get().contains("filename=\"rice_leaf.jpg\""));

        assertTrue(result.success());
        assertEquals("Leaf Blast", result.predictedDisease());
        assertEquals(0.9123, result.confidence(), 0.0001);
        assertEquals(3, result.top3Predictions().size());
        assertEquals("Brown Spot", result.top3Predictions().get(1).disease());
        assertEquals("mobilenetv2-rice-v1", result.modelVersion());
        assertEquals("Advisory notice from model", result.warning());
    }

    @Test
    void predictRiceDisease_throwsServiceUnavailableWhenDisabled() {
        PythonFastApiAiClient client = clientFor("http://127.0.0.1:8000", false, 5000L);
        assertThrows(ServiceUnavailableException.class,
                () -> client.predictRiceDisease(sampleJpegBytes(), "leaf.jpg", "image/jpeg"));
    }

    @Test
    void predictRiceDisease_throwsServiceUnavailableWhenTimedOut() throws Exception {
        String baseUrl = startServer(200, "application/json", "{}", 1500L, null, null, null);
        PythonFastApiAiClient client = clientFor(baseUrl, true, 300L);
        assertThrows(ServiceUnavailableException.class,
                () -> client.predictRiceDisease(sampleJpegBytes(), "leaf.jpg", "image/jpeg"));
    }

    @Test
    void predictRiceDisease_throwsServiceUnavailableWhenServerUnreachable() throws Exception {
        int unusedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            unusedPort = socket.getLocalPort();
        }
        PythonFastApiAiClient client = clientFor("http://127.0.0.1:" + unusedPort, true, 2000L);
        assertThrows(ServiceUnavailableException.class,
                () -> client.predictRiceDisease(sampleJpegBytes(), "leaf.jpg", "image/jpeg"));
    }

    @Test
    void predictRiceDisease_mapsPythonValidation415ToBadRequest() throws Exception {
        String errJson = """
                {
                  "success": false,
                  "error": {
                    "code": "UNSUPPORTED_IMAGE_FORMAT",
                    "message": "Unsupported image content format."
                  }
                }
                """;
        String baseUrl = startServer(415, "application/json", errJson, 0L, null, null, null);
        PythonFastApiAiClient client = clientFor(baseUrl, true, 5000L);

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> client.predictRiceDisease(sampleJpegBytes(), "leaf.jpg", "image/jpeg"));
        assertEquals("Unsupported image content format.", ex.getMessage());
    }

    @Test
    void predictRiceDisease_mapsPython503ToServiceUnavailable() throws Exception {
        String errJson = """
                {
                  "success": false,
                  "error": {
                    "code": "MODEL_UNAVAILABLE",
                    "message": "Trained rice disease model checkpoint is missing."
                  }
                }
                """;
        String baseUrl = startServer(503, "application/json", errJson, 0L, null, null, null);
        PythonFastApiAiClient client = clientFor(baseUrl, true, 5000L);

        ServiceUnavailableException ex = assertThrows(ServiceUnavailableException.class,
                () -> client.predictRiceDisease(sampleJpegBytes(), "leaf.jpg", "image/jpeg"));
        assertEquals("Trained rice disease model checkpoint is missing.", ex.getMessage());
    }

    @Test
    void predictRiceDisease_rejectsMalformedOrIncompleteResponse() throws Exception {
        String incompleteJson = """
                {
                  "success": true,
                  "predicted_disease": "Leaf Blast"
                }
                """;
        String baseUrl = startServer(200, "application/json", incompleteJson, 0L, null, null, null);
        PythonFastApiAiClient client = clientFor(baseUrl, true, 5000L);

        assertThrows(ServiceUnavailableException.class,
                () -> client.predictRiceDisease(sampleJpegBytes(), "leaf.jpg", "image/jpeg"));
    }

    @Test
    void predictRiceDisease_rejectsNonJsonResponse() throws Exception {
        String baseUrl = startServer(200, "text/html", "<html>oops</html>", 0L, null, null, null);
        PythonFastApiAiClient client = clientFor(baseUrl, true, 5000L);

        assertThrows(ServiceUnavailableException.class,
                () -> client.predictRiceDisease(sampleJpegBytes(), "leaf.jpg", "image/jpeg"));
    }
}
