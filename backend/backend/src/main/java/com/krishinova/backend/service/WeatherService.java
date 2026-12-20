package com.krishinova.backend.service;

import com.krishinova.backend.dto.response.WeatherResponse;
import com.krishinova.backend.dto.response.WeatherResponse.LocationSuggestion;
import com.krishinova.backend.dto.response.WeatherResponses.AlertsResponse;
import com.krishinova.backend.dto.response.WeatherResponses.CurrentWeatherResponse;
import com.krishinova.backend.dto.response.WeatherResponses.ForecastResponse;

import java.util.List;

public interface WeatherService {

    WeatherResponse getWeatherForecast(Double latitude, Double longitude);

    List<LocationSuggestion> searchLocations(String query);

    CurrentWeatherResponse getCurrentWeather(String location);

    ForecastResponse getForecast(String location, int days);

    AlertsResponse getAlerts(String location);
}
