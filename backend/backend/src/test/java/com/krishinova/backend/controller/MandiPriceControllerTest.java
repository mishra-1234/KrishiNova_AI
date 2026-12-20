package com.krishinova.backend.controller;

import com.krishinova.backend.dto.response.GovernmentMandiPriceResponse;
import com.krishinova.backend.dto.response.MandiComparisonResponse;
import com.krishinova.backend.dto.response.MandiConfigStatusResponse;
import com.krishinova.backend.dto.response.MandiPriceDto;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.exception.RateLimitException;
import com.krishinova.backend.exception.ServiceUnavailableException;
import com.krishinova.backend.repository.UserRepository;
import com.krishinova.backend.security.CustomAccessDeniedHandler;
import com.krishinova.backend.security.CustomAuthenticationEntryPoint;
import com.krishinova.backend.security.JwtAuthenticationFilter;
import com.krishinova.backend.security.JwtService;
import com.krishinova.backend.security.SecurityConfig;
import com.krishinova.backend.service.MandiPriceService;
import com.krishinova.backend.service.provider.GovernmentMandiProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MandiPriceController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        JwtService.class
})
class MandiPriceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private MandiPriceService mandiPriceService;

    @MockitoBean
    private UserRepository userRepository;

    private String farmerToken() {
        User farmer = new User();
        farmer.setId(8L);
        farmer.setEmail("mandi.farmer@example.com");
        farmer.setRole(Role.FARMER);
        farmer.setActive(true);
        when(userRepository.findByEmail("mandi.farmer@example.com")).thenReturn(Optional.of(farmer));
        return jwtService.generateToken(farmer);
    }

    private MandiPriceDto sampleDto() {
        return new MandiPriceDto(
                "Odisha",
                "Ganjam",
                "Brahmapur",
                "Rice",
                "Common",
                "FAQ",
                LocalDate.of(2026, 12, 18),
                "18/12/2026",
                new BigDecimal("2200"),
                new BigDecimal("2450"),
                new BigDecimal("2320"),
                "INR/QUINTAL",
                GovernmentMandiProvider.OFFICIAL_SOURCE
        );
    }

    @Test
    void getMandiPrices_returns401_whenUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/mandi-prices"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getMandiPrices_returns200AndMetadata_forAuthenticatedFarmer() throws Exception {
        String token = farmerToken();
        MandiPriceDto row = sampleDto();
        GovernmentMandiPriceResponse response = new GovernmentMandiPriceResponse(
                List.of(row),
                0,
                20,
                1L,
                1,
                false,
                false,
                LocalDate.of(2026, 12, 18),
                GovernmentMandiProvider.OFFICIAL_DATASET_NAME,
                GovernmentMandiProvider.OFFICIAL_RESOURCE_ID,
                GovernmentMandiProvider.OFFICIAL_SOURCE
        );
        when(mandiPriceService.getMandiPrices("Odisha", null, null, "Rice", null, null, 0, 20))
                .thenReturn(response);

        mockMvc.perform(get("/api/mandi-prices")
                        .param("state", "Odisha")
                        .param("commodity", "Rice")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.resourceId").value(GovernmentMandiProvider.OFFICIAL_RESOURCE_ID))
                .andExpect(jsonPath("$.data.records[0].market").value("Brahmapur"))
                .andExpect(jsonPath("$.data.records[0].modalPrice").value(2320));
    }

    @Test
    void lookupAndCompareEndpoints_return200() throws Exception {
        String token = farmerToken();
        MandiPriceDto row = sampleDto();
        when(mandiPriceService.getAvailableStates()).thenReturn(List.of("Odisha"));
        when(mandiPriceService.getDistrictsByState("Odisha")).thenReturn(List.of("Ganjam"));
        when(mandiPriceService.getMarkets("Odisha", "Ganjam")).thenReturn(List.of("Brahmapur"));
        when(mandiPriceService.getAvailableCommodities(null)).thenReturn(List.of("Rice"));
        when(mandiPriceService.compareMandiPrices("Rice", "Odisha", null, null, null))
                .thenReturn(new MandiComparisonResponse(
                        "Rice", "Odisha", LocalDate.of(2026, 12, 18), row, row, List.of(row),
                        GovernmentMandiProvider.OFFICIAL_DATASET_NAME,
                        GovernmentMandiProvider.OFFICIAL_RESOURCE_ID,
                        GovernmentMandiProvider.OFFICIAL_SOURCE));

        mockMvc.perform(get("/api/mandi-prices/states").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0]").value("Odisha"));

        mockMvc.perform(get("/api/mandi-prices/districts").param("state", "Odisha")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0]").value("Ganjam"));

        mockMvc.perform(get("/api/mandi-prices/markets").param("state", "Odisha").param("district", "Ganjam")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0]").value("Brahmapur"));

        mockMvc.perform(get("/api/mandi-prices/commodities").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0]").value("Rice"));

        mockMvc.perform(get("/api/mandi-prices/compare")
                        .param("commodity", "Rice")
                        .param("state", "Odisha")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.highestModalMandi.market").value("Brahmapur"));
    }

    @Test
    void getStatus_returnsSafeConfigurationStatusWithoutSecret() throws Exception {
        String token = farmerToken();
        when(mandiPriceService.getConfigurationStatus()).thenReturn(new MandiConfigStatusResponse(
                false,
                false,
                GovernmentMandiProvider.OFFICIAL_RESOURCE_ID,
                "https://api.data.gov.in/resource",
                GovernmentMandiProvider.OFFICIAL_DATASET_NAME,
                GovernmentMandiProvider.OFFICIAL_SOURCE,
                "Government Mandi API key is not configured. Set MANDI_API_KEY in environment variables or IntelliJ Run Configuration."
        ));

        mockMvc.perform(get("/api/mandi-prices/status").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.configured").value(false))
                .andExpect(jsonPath("$.data.apiKeyConfigured").value(false))
                .andExpect(jsonPath("$.data.resourceId").value(GovernmentMandiProvider.OFFICIAL_RESOURCE_ID));
    }

    @Test
    void errorStatuses_mapCleanlyTo400_429_503() throws Exception {
        String token = farmerToken();

        when(mandiPriceService.getMandiPrices(null, null, null, null, null, null, -1, 20))
                .thenThrow(new BadRequestException("Page index must be 0 or greater."));
        mockMvc.perform(get("/api/mandi-prices").param("page", "-1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        when(mandiPriceService.getAvailableStates())
                .thenThrow(new RateLimitException("Government Mandi API rate limit exceeded."));
        mockMvc.perform(get("/api/mandi-prices/states").header("Authorization", "Bearer " + token))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.success").value(false));

        when(mandiPriceService.getAvailableCommodities(null))
                .thenThrow(new ServiceUnavailableException("Government Mandi API key is not configured."));
        mockMvc.perform(get("/api/mandi-prices/commodities").header("Authorization", "Bearer " + token))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.success").value(false));
    }
}
