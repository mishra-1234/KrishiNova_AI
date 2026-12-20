package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.response.WeatherResponse;
import com.krishinova.backend.dto.response.WeatherResponse.LocationSuggestion;
import com.krishinova.backend.dto.response.WeatherResponses.AlertsResponse;
import com.krishinova.backend.dto.response.WeatherResponses.CurrentWeatherResponse;
import com.krishinova.backend.dto.response.WeatherResponses.ForecastResponse;
import com.krishinova.backend.service.WeatherService;
import com.krishinova.backend.service.provider.OpenMeteoProvider;
import com.krishinova.backend.service.provider.WeatherProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WeatherServiceImpl implements WeatherService {

    private final WeatherProvider weatherProvider;
    private final OpenMeteoProvider openMeteoProvider;

    @Autowired
    public WeatherServiceImpl(WeatherProvider weatherProvider, OpenMeteoProvider openMeteoProvider) {
        this.weatherProvider = weatherProvider;
        this.openMeteoProvider = openMeteoProvider;
    }

    @Override
    public WeatherResponse getWeatherForecast(Double latitude, Double longitude) {
        return openMeteoProvider.getWeatherForecast(latitude, longitude);
    }

    @Override
    public List<LocationSuggestion> searchLocations(String query) {
        return openMeteoProvider.searchLocations(query);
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
