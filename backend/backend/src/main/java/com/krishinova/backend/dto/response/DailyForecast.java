package com.krishinova.backend.dto.response;

/**
 * Daily 7-day weather forecast item returned from Open-Meteo.
 */
public record DailyForecast(
        String date,
        double minTemperature,
        double maxTemperature,
        String weatherCondition,
        int weatherCode,
        Integer rainProbability,
        double rainfall,
        double windSpeed
) {
}
