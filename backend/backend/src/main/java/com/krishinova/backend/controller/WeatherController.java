package com.krishinova.backend.controller;

import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.WeatherResponse;
import com.krishinova.backend.dto.response.WeatherResponse.LocationSuggestion;
import com.krishinova.backend.dto.response.WeatherResponses.AlertsResponse;
import com.krishinova.backend.dto.response.WeatherResponses.CurrentWeatherResponse;
import com.krishinova.backend.dto.response.WeatherResponses.ForecastResponse;
import com.krishinova.backend.service.WeatherService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/weather")
public class WeatherController {

    private final WeatherService weatherService;

    public WeatherController(WeatherService weatherService) {
        this.weatherService = weatherService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<WeatherResponse>> getWeatherByCoordinates(
            @RequestParam Double latitude,
            @RequestParam Double longitude) {
        return ResponseEntity.ok(ApiResponse.success(
                "Weather forecast fetched successfully",
                weatherService.getWeatherForecast(latitude, longitude)));
    }

    @GetMapping("/locations")
    public ResponseEntity<ApiResponse<List<LocationSuggestion>>> searchLocations(
            @RequestParam String query) {
        return ResponseEntity.ok(ApiResponse.success(
                "Weather locations fetched successfully",
                weatherService.searchLocations(query)));
    }

    @GetMapping("/current")
    public ResponseEntity<ApiResponse<CurrentWeatherResponse>> getCurrentWeather(@RequestParam String location) {
        return ResponseEntity.ok(ApiResponse.success("Current weather fetched successfully",
                weatherService.getCurrentWeather(location)));
    }

    @GetMapping("/forecast")
    public ResponseEntity<ApiResponse<ForecastResponse>> getForecast(
            @RequestParam String location,
            @RequestParam(defaultValue = "5") int days) {
        return ResponseEntity.ok(ApiResponse.success("Weather forecast fetched successfully",
                weatherService.getForecast(location, days)));
    }

    @GetMapping("/alerts")
    public ResponseEntity<ApiResponse<AlertsResponse>> getAlerts(@RequestParam String location) {
        return ResponseEntity.ok(ApiResponse.success("Weather alerts fetched successfully",
                weatherService.getAlerts(location)));
    }
}
