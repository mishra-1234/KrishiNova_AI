package com.krishinova.backend.dto.response;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Structured real-time, hourly, and 7-day forecast response from Open-Meteo.
 */
public record WeatherResponse(
        double latitude,
        double longitude,
        String timezone,
        String provider,
        LocalDateTime fetchedAt,
        CurrentWeather current,
        List<HourlyForecast> hourlyForecast,
        List<DailyForecast> dailyForecast
) {

    public WeatherResponse {
        hourlyForecast = hourlyForecast == null ? List.of() : List.copyOf(hourlyForecast);
        dailyForecast = dailyForecast == null ? List.of() : List.copyOf(dailyForecast);
    }

    public record CurrentWeather(
            String time,
            double temperature,
            Double apparentTemperature,
            double relativeHumidity,
            String weatherCondition,
            int weatherCode,
            double windSpeed,
            Double windDirection,
            double rainfall
    ) {
    }

    public record LocationSuggestion(
            String name,
            String admin1,
            String country,
            double latitude,
            double longitude
    ) {
    }
}
