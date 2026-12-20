package com.krishinova.backend.controller;

import com.krishinova.backend.dto.response.DailyForecast;
import com.krishinova.backend.dto.response.HourlyForecast;
import com.krishinova.backend.dto.response.WeatherResponse;
import com.krishinova.backend.dto.response.WeatherResponse.CurrentWeather;
import com.krishinova.backend.dto.response.WeatherResponse.LocationSuggestion;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.exception.ServiceUnavailableException;
import com.krishinova.backend.repository.UserRepository;
import com.krishinova.backend.security.CustomAccessDeniedHandler;
import com.krishinova.backend.security.CustomAuthenticationEntryPoint;
import com.krishinova.backend.security.JwtAuthenticationFilter;
import com.krishinova.backend.security.JwtService;
import com.krishinova.backend.security.SecurityConfig;
import com.krishinova.backend.service.WeatherService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WeatherController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        JwtService.class
})
class WeatherControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private WeatherService weatherService;

    @MockitoBean
    private UserRepository userRepository;

    private String farmerToken() {
        User farmer = new User();
        farmer.setId(5L);
        farmer.setEmail("weather.farmer@example.com");
        farmer.setRole(Role.FARMER);
        farmer.setActive(true);
        when(userRepository.findByEmail("weather.farmer@example.com")).thenReturn(Optional.of(farmer));
        return jwtService.generateToken(farmer);
    }

    @Test
    void getWeatherByCoordinates_returns401_whenUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/weather")
                        .param("latitude", "20.2961")
                        .param("longitude", "85.8245"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getWeatherByCoordinates_returns200WithForecast_forAuthenticatedFarmer() throws Exception {
        String token = farmerToken();
        WeatherResponse response = new WeatherResponse(
                20.2961,
                85.8245,
                "Asia/Kolkata",
                "Open-Meteo",
                LocalDateTime.of(2026, 12, 18, 20, 30),
                new CurrentWeather("2026-12-18T20:30", 26.5, 28.0, 72.0, "Mainly clear", 1, 9.4, 135.0, 0.0),
                List.of(new HourlyForecast("2026-12-18T21:00", 25.8, "Mainly clear", 1, 10, 0.0, 8.8)),
                List.of(new DailyForecast("2026-12-18", 18.4, 29.2, "Mainly clear", 1, 15, 0.0, 12.1))
        );
        when(weatherService.getWeatherForecast(20.2961, 85.8245)).thenReturn(response);

        mockMvc.perform(get("/api/weather")
                        .param("latitude", "20.2961")
                        .param("longitude", "85.8245")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.provider").value("Open-Meteo"))
                .andExpect(jsonPath("$.data.current.temperature").value(26.5))
                .andExpect(jsonPath("$.data.current.weatherCode").value(1))
                .andExpect(jsonPath("$.data.hourlyForecast.length()").value(1))
                .andExpect(jsonPath("$.data.dailyForecast.length()").value(1));
    }

    @Test
    void getWeatherByCoordinates_returns400_onInvalidOrMissingParams() throws Exception {
        String token = farmerToken();
        when(weatherService.getWeatherForecast(95.0, 85.0))
                .thenThrow(new BadRequestException("Latitude must be a valid number between -90 and 90."));

        mockMvc.perform(get("/api/weather")
                        .param("latitude", "95.0")
                        .param("longitude", "85.0")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/weather")
                        .param("latitude", "not-a-number")
                        .param("longitude", "85.0")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/weather")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void getWeatherByCoordinates_returns503_whenOpenMeteoUnavailable() throws Exception {
        String token = farmerToken();
        when(weatherService.getWeatherForecast(20.2961, 85.8245))
                .thenThrow(new ServiceUnavailableException("Weather service (Open-Meteo) is currently unavailable."));

        mockMvc.perform(get("/api/weather")
                        .param("latitude", "20.2961")
                        .param("longitude", "85.8245")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void searchLocations_returns200_forAuthenticatedUser() throws Exception {
        String token = farmerToken();
        when(weatherService.searchLocations("Cuttack")).thenReturn(List.of(
                new LocationSuggestion("Cuttack", "Odisha", "India", 20.4625, 85.8830)
        ));

        mockMvc.perform(get("/api/weather/locations")
                        .param("query", "Cuttack")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].name").value("Cuttack"));
    }
}
