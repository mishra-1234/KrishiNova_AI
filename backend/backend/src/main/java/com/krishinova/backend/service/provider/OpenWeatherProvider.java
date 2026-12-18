package com.krishinova.backend.service.provider;

import com.krishinova.backend.dto.response.WeatherResponses.AlertsResponse;
import com.krishinova.backend.dto.response.WeatherResponses.CurrentWeatherResponse;
import com.krishinova.backend.dto.response.WeatherResponses.ForecastDay;
import com.krishinova.backend.dto.response.WeatherResponses.ForecastResponse;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.exception.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class OpenWeatherProvider implements WeatherProvider {

    private static final Logger log = LoggerFactory.getLogger(OpenWeatherProvider.class);

    private final RestClient restClient;
    private final String apiKey;
    private final String baseUrl;

    public OpenWeatherProvider(
            RestClient externalRestClient,
            @Value("${app.weather.api-key:}") String apiKey,
            @Value("${app.weather.base-url:https://api.openweathermap.org/data/2.5}") String baseUrl) {
        this.restClient = externalRestClient;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
    }

    @Override
    public CurrentWeatherResponse getCurrentWeather(String location) {
        String cleanLocation = validateLocationAndConfig(location);
        try {
            JsonNode root = restClient.get()
                    .uri(baseUrl + "/weather?q={q}&appid={key}&units=metric", cleanLocation, apiKey)
                    .retrieve()
                    .body(JsonNode.class);
            if (root == null || !root.has("main")) {
                throw new ServiceUnavailableException("Weather provider returned an invalid response.");
            }
            double temp = root.path("main").path("temp").asDouble();
            double humidity = root.path("main").path("humidity").asDouble();
            double wind = root.path("wind").path("speed").asDouble();
            String condition = root.path("weather").isArray() && !root.path("weather").isEmpty()
                    ? root.path("weather").get(0).path("description").asString("Unknown")
                    : "Unknown";
            return new CurrentWeatherResponse(
                    cleanLocation, temp, humidity, wind, condition, "OpenWeather",
                    LocalDateTime.now(Clock.systemDefaultZone())
            );
        } catch (RestClientException ex) {
            log.warn("Weather current lookup failed for location={}: {}", cleanLocation, ex.getMessage());
            throw new ServiceUnavailableException("Weather provider is currently unreachable or timed out.");
        }
    }

    @Override
    public ForecastResponse getForecast(String location, int days) {
        String cleanLocation = validateLocationAndConfig(location);
        int boundedDays = Math.min(Math.max(1, days), 7);
        try {
            JsonNode root = restClient.get()
                    .uri(baseUrl + "/forecast?q={q}&appid={key}&units=metric", cleanLocation, apiKey)
                    .retrieve()
                    .body(JsonNode.class);
            if (root == null || !root.has("list") || !root.path("list").isArray()) {
                throw new ServiceUnavailableException("Weather forecast provider returned an invalid response.");
            }
            List<ForecastDay> forecastDays = new ArrayList<>();
            JsonNode list = root.path("list");
            for (int i = 0; i < list.size() && forecastDays.size() < boundedDays; i += 8) {
                JsonNode item = list.get(i);
                LocalDate date = LocalDate.now(Clock.systemDefaultZone()).plusDays(forecastDays.size());
                double minT = item.path("main").path("temp_min").asDouble();
                double maxT = item.path("main").path("temp_max").asDouble();
                double humidity = item.path("main").path("humidity").asDouble();
                double rain = item.path("rain").path("3h").asDouble(0.0);
                String cond = item.path("weather").isArray() && !item.path("weather").isEmpty()
                        ? item.path("weather").get(0).path("description").asString("Unknown")
                        : "Unknown";
                forecastDays.add(new ForecastDay(date, minT, maxT, humidity, rain, cond));
            }
            return new ForecastResponse(cleanLocation, "OpenWeather", forecastDays);
        } catch (RestClientException ex) {
            log.warn("Weather forecast lookup failed for location={}: {}", cleanLocation, ex.getMessage());
            throw new ServiceUnavailableException("Weather forecast provider is currently unreachable or timed out.");
        }
    }

    @Override
    public AlertsResponse getAlerts(String location) {
        String cleanLocation = validateLocationAndConfig(location);
        // Basic OpenWeather 2.5 free endpoint does not supply severe alerts without OneCall 3.0;
        // return empty alerts from verified provider check rather than fake alerts.
        getCurrentWeather(cleanLocation);
        return new AlertsResponse(cleanLocation, "OpenWeather", List.of());
    }

    private String validateLocationAndConfig(String location) {
        if (location == null || location.isBlank()) {
            throw new BadRequestException("Location query parameter is required");
        }
        if (apiKey.isBlank() || baseUrl.isBlank()) {
            throw new ServiceUnavailableException(
                    "Weather provider is not configured. Set WEATHER_API_KEY in environment variables.");
        }
        return location.trim();
    }
}
