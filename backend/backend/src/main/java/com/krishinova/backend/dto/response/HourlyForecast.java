package com.krishinova.backend.dto.response;

/**
 * Hourly weather forecast item returned from Open-Meteo.
 */
public record HourlyForecast(
        String time,
        double temperature,
        String weatherCondition,
        int weatherCode,
        Integer rainProbability,
        double rainfall,
        double windSpeed
) {
}
