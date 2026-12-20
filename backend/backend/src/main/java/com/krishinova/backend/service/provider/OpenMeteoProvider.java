package com.krishinova.backend.service.provider;

import com.krishinova.backend.dto.response.DailyForecast;
import com.krishinova.backend.dto.response.HourlyForecast;
import com.krishinova.backend.dto.response.WeatherResponse;
import com.krishinova.backend.dto.response.WeatherResponse.CurrentWeather;
import com.krishinova.backend.dto.response.WeatherResponse.LocationSuggestion;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.exception.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Integrates with the free, keyless Open-Meteo Forecast and Geocoding APIs.
 */
@Component
public class OpenMeteoProvider {

    private static final Logger log = LoggerFactory.getLogger(OpenMeteoProvider.class);
    private static final int MAX_HOURLY_ITEMS = 24;
    private static final int MAX_DAILY_ITEMS = 7;

    private final RestClient restClient;
    private final String forecastBaseUrl;
    private final String geocodingBaseUrl;

    public OpenMeteoProvider(
            RestClient externalRestClient,
            @Value("${app.weather.open-meteo-url:https://api.open-meteo.com/v1}") String forecastBaseUrl,
            @Value("${app.weather.open-meteo-geocoding-url:https://geocoding-api.open-meteo.com/v1}") String geocodingBaseUrl) {
        this.restClient = externalRestClient;
        this.forecastBaseUrl = normalizeUrl(forecastBaseUrl);
        this.geocodingBaseUrl = normalizeUrl(geocodingBaseUrl);
    }

    public WeatherResponse getWeatherForecast(Double latitude, Double longitude) {
        validateCoordinates(latitude, longitude);
        if (forecastBaseUrl.isBlank()) {
            throw new ServiceUnavailableException("Open-Meteo weather provider URL is not configured.");
        }

        String url = UriComponentsBuilder.fromUriString(forecastBaseUrl + "/forecast")
                .queryParam("latitude", latitude)
                .queryParam("longitude", longitude)
                .queryParam("current",
                        "temperature_2m,relative_humidity_2m,apparent_temperature,rain,precipitation,weather_code,wind_speed_10m,wind_direction_10m")
                .queryParam("hourly",
                        "temperature_2m,precipitation_probability,rain,precipitation,weather_code,wind_speed_10m")
                .queryParam("daily",
                        "weather_code,temperature_2m_max,temperature_2m_min,rain_sum,precipitation_sum,precipitation_probability_max,wind_speed_10m_max")
                .queryParam("timezone", "auto")
                .queryParam("forecast_days", MAX_DAILY_ITEMS)
                .build()
                .toUriString();

        try {
            JsonNode root = restClient.get()
                    .uri(url)
                    .retrieve()
                    .body(JsonNode.class);
            return parseForecastResponse(root, latitude, longitude);
        } catch (RestClientException | HttpMessageConversionException | JacksonException ex) {
            log.warn("Open-Meteo forecast request failed for lat={}, lon={}: {}", latitude, longitude, ex.getMessage());
            throw new ServiceUnavailableException(
                    "Weather service (Open-Meteo) is currently unavailable or timed out. Please try again later.");
        }
    }

    public List<LocationSuggestion> searchLocations(String query) {
        if (query == null || query.trim().length() < 2) {
            throw new BadRequestException("Location search query must contain at least 2 characters.");
        }
        if (geocodingBaseUrl.isBlank()) {
            throw new ServiceUnavailableException("Open-Meteo geocoding provider URL is not configured.");
        }

        String cleanQuery = query.trim();
        String url = UriComponentsBuilder.fromUriString(geocodingBaseUrl + "/search")
                .queryParam("name", cleanQuery)
                .queryParam("count", 6)
                .queryParam("language", "en")
                .queryParam("format", "json")
                .build()
                .encode()
                .toUriString();

        try {
            JsonNode root = restClient.get()
                    .uri(url)
                    .retrieve()
                    .body(JsonNode.class);
            if (root == null || !root.isObject()) {
                throw new ServiceUnavailableException("Location search service returned an empty response.");
            }
            JsonNode results = root.get("results");
            if (results == null || !results.isArray() || results.isEmpty()) {
                return List.of();
            }
            List<LocationSuggestion> suggestions = new ArrayList<>();
            for (JsonNode item : results) {
                String name = item.path("name").asString("").trim();
                JsonNode latNode = item.get("latitude");
                JsonNode lonNode = item.get("longitude");
                if (!name.isEmpty() && latNode != null && latNode.isNumber() && lonNode != null && lonNode.isNumber()) {
                    suggestions.add(new LocationSuggestion(
                            name,
                            item.path("admin1").asString("").trim(),
                            item.path("country").asString("").trim(),
                            latNode.asDouble(),
                            lonNode.asDouble()
                    ));
                }
            }
            return suggestions;
        } catch (RestClientException | HttpMessageConversionException | JacksonException ex) {
            log.warn("Open-Meteo geocoding lookup failed: {}", ex.getMessage());
            throw new ServiceUnavailableException(
                    "Location lookup service is currently unavailable. Enter latitude and longitude manually.");
        }
    }

    private WeatherResponse parseForecastResponse(JsonNode root, double requestedLat, double requestedLon) {
        if (root == null || !root.isObject()) {
            throw new ServiceUnavailableException("Weather service returned an empty response.");
        }
        if (root.path("error").asBoolean(false)) {
            throw new ServiceUnavailableException("Weather service could not process the requested coordinates.");
        }

        JsonNode currentNode = root.get("current");
        JsonNode hourlyNode = root.get("hourly");
        JsonNode dailyNode = root.get("daily");

        if (currentNode == null || !currentNode.isObject() || !currentNode.path("temperature_2m").isNumber()) {
            throw new ServiceUnavailableException("Weather service returned incomplete current weather data.");
        }
        if (hourlyNode == null || !hourlyNode.path("time").isArray() || hourlyNode.path("time").isEmpty()) {
            throw new ServiceUnavailableException("Weather service returned incomplete hourly forecast data.");
        }
        if (dailyNode == null || !dailyNode.path("time").isArray() || dailyNode.path("time").isEmpty()) {
            throw new ServiceUnavailableException("Weather service returned incomplete 7-day forecast data.");
        }

        double resolvedLat = root.path("latitude").isNumber() ? root.path("latitude").asDouble() : requestedLat;
        double resolvedLon = root.path("longitude").isNumber() ? root.path("longitude").asDouble() : requestedLon;
        String timezone = root.path("timezone").asString("auto");

        int currentCode = currentNode.path("weather_code").asInt(0);
        String currentTimeStr = currentNode.path("time").asString("");
        double currentTemp = currentNode.path("temperature_2m").asDouble();
        Double apparentTemp = currentNode.path("apparent_temperature").isNumber()
                ? currentNode.path("apparent_temperature").asDouble()
                : null;
        double relativeHumidity = currentNode.path("relative_humidity_2m").asDouble(0.0);
        double windSpeed = currentNode.path("wind_speed_10m").asDouble(0.0);
        Double windDirection = currentNode.path("wind_direction_10m").isNumber()
                ? currentNode.path("wind_direction_10m").asDouble()
                : null;
        double currentRain = resolveRainfall(currentNode.get("rain"), currentNode.get("precipitation"));

        CurrentWeather current = new CurrentWeather(
                currentTimeStr,
                currentTemp,
                apparentTemp,
                relativeHumidity,
                mapWeatherCodeToCondition(currentCode),
                currentCode,
                windSpeed,
                windDirection,
                currentRain
        );

        List<HourlyForecast> hourlyList = parseHourlyForecast(hourlyNode, currentTimeStr);
        List<DailyForecast> dailyList = parseDailyForecast(dailyNode);

        return new WeatherResponse(
                resolvedLat,
                resolvedLon,
                timezone,
                "Open-Meteo",
                LocalDateTime.now(Clock.systemDefaultZone()),
                current,
                hourlyList,
                dailyList
        );
    }

    private List<HourlyForecast> parseHourlyForecast(JsonNode hourlyNode, String currentTimeStr) {
        JsonNode timeArr = hourlyNode.path("time");
        JsonNode tempArr = hourlyNode.path("temperature_2m");
        JsonNode probArr = hourlyNode.path("precipitation_probability");
        JsonNode rainArr = hourlyNode.path("rain");
        JsonNode precipArr = hourlyNode.path("precipitation");
        JsonNode codeArr = hourlyNode.path("weather_code");
        JsonNode windArr = hourlyNode.path("wind_speed_10m");

        LocalDateTime cutoffHour = parseHourCutoff(currentTimeStr);
        int startIdx = 0;
        if (cutoffHour != null) {
            for (int i = 0; i < timeArr.size(); i++) {
                LocalDateTime slot = parseDateTimeSafe(timeArr.get(i).asString(""));
                if (slot != null && !slot.isBefore(cutoffHour)) {
                    startIdx = i;
                    break;
                }
            }
        }

        List<HourlyForecast> items = new ArrayList<>();
        for (int i = startIdx; i < timeArr.size() && items.size() < MAX_HOURLY_ITEMS; i++) {
            JsonNode tempNode = tempArr.get(i);
            if (tempNode == null || !tempNode.isNumber()) {
                continue;
            }
            int code = numberOrDefaultInt(codeArr.get(i), 0);
            Integer prob = probArr.get(i) != null && probArr.get(i).isNumber()
                    ? probArr.get(i).asInt()
                    : null;
            double rain = resolveRainfall(rainArr.get(i), precipArr.get(i));
            double wind = numberOrDefaultDouble(windArr.get(i), 0.0);

            items.add(new HourlyForecast(
                    timeArr.get(i).asString(""),
                    tempNode.asDouble(),
                    mapWeatherCodeToCondition(code),
                    code,
                    prob,
                    rain,
                    wind
            ));
        }
        return items;
    }

    private List<DailyForecast> parseDailyForecast(JsonNode dailyNode) {
        JsonNode timeArr = dailyNode.path("time");
        JsonNode minArr = dailyNode.path("temperature_2m_min");
        JsonNode maxArr = dailyNode.path("temperature_2m_max");
        JsonNode codeArr = dailyNode.path("weather_code");
        JsonNode probArr = dailyNode.path("precipitation_probability_max");
        JsonNode rainArr = dailyNode.path("rain_sum");
        JsonNode precipArr = dailyNode.path("precipitation_sum");
        JsonNode windArr = dailyNode.path("wind_speed_10m_max");

        List<DailyForecast> items = new ArrayList<>();
        for (int i = 0; i < timeArr.size() && items.size() < MAX_DAILY_ITEMS; i++) {
            JsonNode minNode = minArr.get(i);
            JsonNode maxNode = maxArr.get(i);
            if (minNode == null || !minNode.isNumber() || maxNode == null || !maxNode.isNumber()) {
                continue;
            }
            int code = numberOrDefaultInt(codeArr.get(i), 0);
            Integer prob = probArr.get(i) != null && probArr.get(i).isNumber()
                    ? probArr.get(i).asInt()
                    : null;
            double rain = resolveRainfall(rainArr.get(i), precipArr.get(i));
            double wind = numberOrDefaultDouble(windArr.get(i), 0.0);

            items.add(new DailyForecast(
                    timeArr.get(i).asString(""),
                    minNode.asDouble(),
                    maxNode.asDouble(),
                    mapWeatherCodeToCondition(code),
                    code,
                    prob,
                    rain,
                    wind
            ));
        }
        return items;
    }

    private void validateCoordinates(Double latitude, Double longitude) {
        if (latitude == null || !Double.isFinite(latitude) || latitude < -90.0 || latitude > 90.0) {
            throw new BadRequestException("Latitude must be a valid number between -90 and 90.");
        }
        if (longitude == null || !Double.isFinite(longitude) || longitude < -180.0 || longitude > 180.0) {
            throw new BadRequestException("Longitude must be a valid number between -180 and 180.");
        }
    }

    private double resolveRainfall(JsonNode rainNode, JsonNode precipNode) {
        double rain = rainNode != null && rainNode.isNumber() ? rainNode.asDouble() : 0.0;
        double precip = precipNode != null && precipNode.isNumber() ? precipNode.asDouble() : 0.0;
        return Math.max(rain, precip);
    }

    private double numberOrDefaultDouble(JsonNode node, double fallback) {
        return node != null && node.isNumber() ? node.asDouble() : fallback;
    }

    private int numberOrDefaultInt(JsonNode node, int fallback) {
        return node != null && node.isNumber() ? node.asInt() : fallback;
    }

    private LocalDateTime parseHourCutoff(String currentTimeStr) {
        LocalDateTime parsed = parseDateTimeSafe(currentTimeStr);
        return parsed != null ? parsed.truncatedTo(ChronoUnit.HOURS) : null;
    }

    private LocalDateTime parseDateTimeSafe(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(value.trim());
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    public static String mapWeatherCodeToCondition(int code) {
        return switch (code) {
            case 0 -> "Clear sky";
            case 1 -> "Mainly clear";
            case 2 -> "Partly cloudy";
            case 3 -> "Overcast";
            case 45 -> "Fog";
            case 48 -> "Depositing rime fog";
            case 51 -> "Light drizzle";
            case 53 -> "Moderate drizzle";
            case 55 -> "Dense drizzle";
            case 56, 57 -> "Freezing drizzle";
            case 61 -> "Slight rain";
            case 63 -> "Moderate rain";
            case 65 -> "Heavy rain";
            case 66, 67 -> "Freezing rain";
            case 71 -> "Slight snow fall";
            case 73 -> "Moderate snow fall";
            case 75 -> "Heavy snow fall";
            case 77 -> "Snow grains";
            case 80 -> "Slight rain showers";
            case 81 -> "Moderate rain showers";
            case 82 -> "Violent rain showers";
            case 85, 86 -> "Snow showers";
            case 95 -> "Thunderstorm";
            case 96, 99 -> "Thunderstorm with hail";
            default -> "Variable conditions";
        };
    }

    private static String normalizeUrl(String url) {
        return url == null ? "" : url.trim().replaceAll("/+$", "");
    }
}
