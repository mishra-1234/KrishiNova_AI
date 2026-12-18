package com.krishinova.backend.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class WeatherResponses {

    private WeatherResponses() {
    }

    public record CurrentWeatherResponse(
            String location,
            double temperatureCelsius,
            double humidityPercent,
            double windSpeedMps,
            String condition,
            String provider,
            LocalDateTime observedAt
    ) {
    }

    public record ForecastDay(
            LocalDate date,
            double minTempCelsius,
            double maxTempCelsius,
            double humidityPercent,
            double rainfallMm,
            String condition
    ) {
    }

    public record ForecastResponse(
            String location,
            String provider,
            List<ForecastDay> days
    ) {
    }

    public record WeatherAlertItem(
            String title,
            String severity,
            String description,
            LocalDateTime effectiveAt
    ) {
    }

    public record AlertsResponse(
            String location,
            String provider,
            List<WeatherAlertItem> alerts
    ) {
    }
}
