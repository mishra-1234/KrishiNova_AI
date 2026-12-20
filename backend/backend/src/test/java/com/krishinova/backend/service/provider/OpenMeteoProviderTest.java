package com.krishinova.backend.service.provider;

import com.krishinova.backend.dto.response.WeatherResponse;
import com.krishinova.backend.dto.response.WeatherResponse.LocationSuggestion;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.exception.ServiceUnavailableException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenMeteoProviderTest {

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
            AtomicReference<String> capturedQuery) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            if (capturedQuery != null) {
                capturedQuery.set(exchange.getRequestURI().getPath() + "?" + exchange.getRequestURI().getRawQuery());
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

    private OpenMeteoProvider providerFor(String baseUrl, long readTimeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(2000));
        factory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
        RestClient client = RestClient.builder().requestFactory(factory).build();
        return new OpenMeteoProvider(client, baseUrl, baseUrl);
    }

    @Test
    void getWeatherForecast_fetchesAndParsesOpenMeteoPayload() throws Exception {
        AtomicReference<String> capturedUri = new AtomicReference<>();
        String json = """
                {
                  "latitude": 20.25,
                  "longitude": 85.875,
                  "timezone": "Asia/Kolkata",
                  "current": {
                    "time": "2026-12-18T14:15",
                    "temperature_2m": 28.4,
                    "apparent_temperature": 30.1,
                    "relative_humidity_2m": 64,
                    "rain": 0.0,
                    "precipitation": 0.2,
                    "weather_code": 2,
                    "wind_speed_10m": 12.5,
                    "wind_direction_10m": 140
                  },
                  "hourly": {
                    "time": [
                      "2026-12-18T13:00",
                      "2026-12-18T14:00",
                      "2026-12-18T15:00"
                    ],
                    "temperature_2m": [27.0, 28.4, 27.9],
                    "precipitation_probability": [10, 20, 45],
                    "rain": [0.0, 0.2, 1.5],
                    "precipitation": [0.0, 0.2, 1.5],
                    "weather_code": [1, 2, 61],
                    "wind_speed_10m": [10.0, 12.5, 14.0]
                  },
                  "daily": {
                    "time": [
                      "2026-12-18",
                      "2026-12-19",
                      "2026-12-20",
                      "2026-12-21",
                      "2026-12-22",
                      "2026-12-23",
                      "2026-12-24"
                    ],
                    "weather_code": [2, 61, 63, 0, 1, 2, 3],
                    "temperature_2m_min": [18.0, 19.0, 18.5, 17.5, 18.0, 18.2, 19.1],
                    "temperature_2m_max": [29.5, 28.0, 26.5, 30.0, 31.2, 30.8, 29.4],
                    "rain_sum": [0.5, 4.2, 12.0, 0.0, 0.0, 0.0, 1.1],
                    "precipitation_sum": [0.5, 4.2, 12.0, 0.0, 0.0, 0.0, 1.1],
                    "precipitation_probability_max": [25, 65, 85, 5, 10, 15, 30],
                    "wind_speed_10m_max": [14.0, 18.5, 24.0, 11.0, 10.5, 12.0, 15.0]
                  }
                }
                """;
        String baseUrl = startServer(200, json, 0L, capturedUri);
        OpenMeteoProvider provider = providerFor(baseUrl, 5000L);

        WeatherResponse response = provider.getWeatherForecast(20.2961, 85.8245);

        assertTrue(capturedUri.get().startsWith("/forecast?latitude=20.2961&longitude=85.8245"));
        assertTrue(capturedUri.get().contains("forecast_days=7"));
        assertTrue(capturedUri.get().contains("timezone=auto"));

        assertEquals("Asia/Kolkata", response.timezone());
        assertEquals("Open-Meteo", response.provider());
        assertNotNull(response.fetchedAt());
        assertEquals(28.4, response.current().temperature());
        assertEquals(30.1, response.current().apparentTemperature());
        assertEquals(64.0, response.current().relativeHumidity());
        assertEquals("Partly cloudy", response.current().weatherCondition());
        assertEquals(2, response.current().weatherCode());
        assertEquals(12.5, response.current().windSpeed());
        assertEquals(140.0, response.current().windDirection());
        assertEquals(0.2, response.current().rainfall());

        // 13:00 skipped because current time is 14:15 (cutoff 14:00)
        assertEquals(2, response.hourlyForecast().size());
        assertEquals("2026-12-18T14:00", response.hourlyForecast().get(0).time());
        assertEquals("Slight rain", response.hourlyForecast().get(1).weatherCondition());
        assertEquals(45, response.hourlyForecast().get(1).rainProbability());

        assertEquals(7, response.dailyForecast().size());
        assertEquals("2026-12-20", response.dailyForecast().get(2).date());
        assertEquals(12.0, response.dailyForecast().get(2).rainfall());
        assertEquals(85, response.dailyForecast().get(2).rainProbability());
    }

    @Test
    void getWeatherForecast_rejectsInvalidCoordinates() {
        OpenMeteoProvider provider = providerFor("http://127.0.0.1:8080", 2000L);

        assertThrows(BadRequestException.class, () -> provider.getWeatherForecast(-91.0, 85.0));
        assertThrows(BadRequestException.class, () -> provider.getWeatherForecast(90.1, 85.0));
        assertThrows(BadRequestException.class, () -> provider.getWeatherForecast(20.0, 181.0));
        assertThrows(BadRequestException.class, () -> provider.getWeatherForecast(20.0, -180.5));
        assertThrows(BadRequestException.class, () -> provider.getWeatherForecast(Double.NaN, 85.0));
        assertThrows(BadRequestException.class, () -> provider.getWeatherForecast(null, 85.0));
    }

    @Test
    void getWeatherForecast_throwsServiceUnavailableOnTimeoutAndServerErrors() throws Exception {
        String slowUrl = startServer(200, "{}", 1200L, null);
        OpenMeteoProvider slowProvider = providerFor(slowUrl, 300L);
        assertThrows(ServiceUnavailableException.class, () -> slowProvider.getWeatherForecast(20.0, 85.0));
        server.stop(0);

        String incompleteUrl = startServer(200, "{\"current\": {\"temperature_2m\": 25.0}}", 0L, null);
        OpenMeteoProvider incompleteProvider = providerFor(incompleteUrl, 3000L);
        assertThrows(ServiceUnavailableException.class, () -> incompleteProvider.getWeatherForecast(20.0, 85.0));
        server.stop(0);

        int unusedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            unusedPort = socket.getLocalPort();
        }
        OpenMeteoProvider unreachableProvider = providerFor("http://127.0.0.1:" + unusedPort, 2000L);
        assertThrows(ServiceUnavailableException.class, () -> unreachableProvider.getWeatherForecast(20.0, 85.0));
    }

    @Test
    void searchLocations_returnsMatchesAndValidatesQuery() throws Exception {
        String json = """
                {
                  "results": [
                    {
                      "name": "Bhubaneswar",
                      "admin1": "Odisha",
                      "country": "India",
                      "latitude": 20.2961,
                      "longitude": 85.8245
                    }
                  ]
                }
                """;
        String baseUrl = startServer(200, json, 0L, null);
        OpenMeteoProvider provider = providerFor(baseUrl, 3000L);

        List<LocationSuggestion> results = provider.searchLocations("Bhubaneswar");
        assertEquals(1, results.size());
        assertEquals("Bhubaneswar", results.get(0).name());
        assertEquals("Odisha", results.get(0).admin1());
        assertEquals(20.2961, results.get(0).latitude());

        assertThrows(BadRequestException.class, () -> provider.searchLocations("a"));
    }
}
