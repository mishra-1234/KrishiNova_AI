package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.response.WeatherResponses.AlertsResponse;
import com.krishinova.backend.dto.response.WeatherResponses.CurrentWeatherResponse;
import com.krishinova.backend.dto.response.WeatherResponses.ForecastResponse;
import com.krishinova.backend.service.WeatherService;
import com.krishinova.backend.service.provider.WeatherProvider;
import org.springframework.stereotype.Service;

@Service
public class WeatherServiceImpl implements WeatherService {

    private final WeatherProvider weatherProvider;

    public WeatherServiceImpl(WeatherProvider weatherProvider) {
        this.weatherProvider = weatherProvider;
    }

    @Override
    public CurrentWeatherResponse getCurrentWeather(String location) {
        return weatherProvider.getCurrentWeather(location);
    }

    @Override
    public ForecastResponse getForecast(String location, int days) {
        return weatherProvider.getForecast(location, days);
    }

    @Override
    public AlertsResponse getAlerts(String location) {
        return weatherProvider.getAlerts(location);
    }
}
