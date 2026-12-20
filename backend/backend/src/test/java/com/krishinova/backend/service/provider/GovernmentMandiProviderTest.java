package com.krishinova.backend.service.provider;

import com.krishinova.backend.config.GovernmentMandiProperties;
import com.krishinova.backend.dto.response.MandiPriceDto;
import com.krishinova.backend.exception.RateLimitException;
import com.krishinova.backend.exception.ServiceUnavailableException;
import com.krishinova.backend.service.provider.GovernmentMandiProvider.GovernmentMandiFetchResult;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GovernmentMandiProviderTest {

    private HttpServer server;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    private String startServer(
            int statusCode,
            String body,
            long delayMs,
            AtomicReference<String> capturedUri) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            if (capturedUri != null) {
                capturedUri.set(exchange.getRequestURI().getPath() + "?" + exchange.getRequestURI().getRawQuery());
            }
            if (delayMs > 0) {
                try {
                    Thread.sleep(delayMs);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            }
            byte[] respBytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(statusCode, respBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(respBytes);
            }
        });
        server.start();
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private GovernmentMandiProvider providerFor(String baseUrl, String apiKey, long readTimeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(2000));
        factory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
        RestClient client = RestClient.builder().requestFactory(factory).build();
        return new GovernmentMandiProvider(
                client,
                apiKey,
                GovernmentMandiProperties.DEFAULT_RESOURCE_ID,
                baseUrl
        );
    }

    @Test
    void fetchRecords_parsesOfficialAgmarknetPayloadAndMapsDto() throws Exception {
        AtomicReference<String> capturedUri = new AtomicReference<>();
        String json = """
                {
                  "title": "Current Daily Price of Various Commodities from Various Markets (Mandi)",
                  "total": 42,
                  "count": 2,
                  "records": [
                    {
                      "state": "Odisha",
                      "district": "Ganjam",
                      "market": "Brahmapur",
                      "commodity": "Rice",
                      "variety": "Common",
                      "grade": "FAQ",
                      "arrival_date": "18/12/2026",
                      "min_price": "2200",
                      "max_price": "2450",
                      "modal_price": "2320"
                    }
                  ]
                }
                """;
        String baseUrl = startServer(200, json, 0L, capturedUri);
        GovernmentMandiProvider provider = providerFor(baseUrl, "test-valid-key", 5000L);

        assertTrue(provider.isConfigured());
        GovernmentMandiFetchResult result = provider.fetchRecords(
                "Odisha", null, null, "Rice", LocalDate.of(2026, 12, 18), 0, 20);

        String uri = capturedUri.get();
        assertTrue(uri.startsWith("/" + GovernmentMandiProperties.DEFAULT_RESOURCE_ID));
        assertTrue(uri.contains("api-key=test-valid-key"));
        assertTrue(uri.contains("format=json"));

        assertEquals(42L, result.total());
        assertEquals(1, result.records().size());
        MandiPriceDto first = result.records().getFirst();
        assertEquals("Odisha", first.state());
        assertEquals("Brahmapur", first.market());
        assertEquals(LocalDate.of(2026, 12, 18), first.arrivalDate());
        assertEquals(new BigDecimal("2320"), first.modalPrice());
        assertEquals("INR/QUINTAL", first.priceUnit());
    }

    @Test
    void fetchRecords_rejectsMissingAndPlaceholderApiKeys() {
        GovernmentMandiProvider missingKey = providerFor("https://api.data.gov.in/resource", "", 3000L);
        assertFalse(missingKey.isConfigured());
        ServiceUnavailableException missingEx = assertThrows(ServiceUnavailableException.class,
                () -> missingKey.fetchRecords("Odisha", null, null, null, null, 0, 20));
        assertTrue(missingEx.getMessage().contains("MANDI_API_KEY"));

        GovernmentMandiProvider placeholderKey = providerFor(
                "https://api.data.gov.in/resource", "your_data_gov_in_api_key", 3000L);
        assertFalse(placeholderKey.isConfigured());
        ServiceUnavailableException placeholderEx = assertThrows(ServiceUnavailableException.class,
                () -> placeholderKey.fetchRecords("Odisha", null, null, null, null, 0, 20));
        assertTrue(placeholderEx.getMessage().contains("placeholder"));
    }

    @Test
    void fetchRecords_handlesRateLimitAndInvalidApiKeyWithoutLeakingSecret() throws Exception {
        String rateLimitUrl = startServer(429, "{\"message\":\"Too many requests\"}", 0L, null);
        GovernmentMandiProvider rateLimited = providerFor(rateLimitUrl, "top-secret-key-999", 3000L);
        assertThrows(RateLimitException.class,
                () -> rateLimited.fetchRecords("Odisha", null, null, null, null, 0, 20));
        server.stop(0);

        String authErrUrl = startServer(403, "{\"message\":\"Forbidden\"}", 0L, null);
        GovernmentMandiProvider badKeyProvider = providerFor(authErrUrl, "top-secret-key-999", 3000L);
        ServiceUnavailableException httpAuthEx = assertThrows(ServiceUnavailableException.class,
                () -> badKeyProvider.fetchRecords("Odisha", null, null, null, null, 0, 20));
        assertFalse(httpAuthEx.getMessage().contains("top-secret-key-999"));
        assertTrue(httpAuthEx.getMessage().contains("rejected the configured MANDI_API_KEY"));
        server.stop(0);

        String jsonAuthErrUrl = startServer(200, "{\"status\":\"error\",\"message\":\"Invalid API key\"}", 0L, null);
        GovernmentMandiProvider jsonAuthProvider = providerFor(jsonAuthErrUrl, "bad-key-123", 3000L);
        ServiceUnavailableException jsonAuthEx = assertThrows(ServiceUnavailableException.class,
                () -> jsonAuthProvider.fetchRecords("Odisha", null, null, null, null, 0, 20));
        assertFalse(jsonAuthEx.getMessage().contains("bad-key-123"));
        assertTrue(jsonAuthEx.getMessage().contains("rejected the configured MANDI_API_KEY"));
    }

    @Test
    void fetchRecords_distinguishesTimeoutUnreachableAndMalformedResponses() throws Exception {
        String slowUrl = startServer(200, "{}", 1200L, null);
        GovernmentMandiProvider slowProvider = providerFor(slowUrl, "secret", 300L);
        ServiceUnavailableException timeoutEx = assertThrows(ServiceUnavailableException.class,
                () -> slowProvider.fetchRecords(null, null, null, null, null, 0, 20));
        assertFalse(timeoutEx.getMessage().contains("secret"));
        assertTrue(timeoutEx.getMessage().toLowerCase().contains("timed out"));
        server.stop(0);

        String incompleteUrl = startServer(200, "{\"title\":\"Missing records\"}", 0L, null);
        GovernmentMandiProvider incompleteProvider = providerFor(incompleteUrl, "secret", 3000L);
        assertThrows(ServiceUnavailableException.class,
                () -> incompleteProvider.fetchRecords(null, null, null, null, null, 0, 20));
        server.stop(0);

        int unusedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            unusedPort = socket.getLocalPort();
        }
        GovernmentMandiProvider downProvider = providerFor("http://127.0.0.1:" + unusedPort, "secret", 2000L);
        ServiceUnavailableException unreachableEx = assertThrows(ServiceUnavailableException.class,
                () -> downProvider.fetchRecords(null, null, null, null, null, 0, 20));
        assertTrue(unreachableEx.getMessage().toLowerCase().contains("unreachable"));
    }
}
