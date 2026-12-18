package com.krishinova.backend.service.provider;

import com.krishinova.backend.dto.response.WeatherResponses.AlertsResponse;
import com.krishinova.backend.dto.response.WeatherResponses.CurrentWeatherResponse;
import com.krishinova.backend.dto.response.WeatherResponses.ForecastResponse;

public interface WeatherProvider {

    CurrentWeatherResponse getCurrentWeather(String location);

    ForecastResponse getForecast(String location, int days);

    AlertsResponse getAlerts(String location);
}
