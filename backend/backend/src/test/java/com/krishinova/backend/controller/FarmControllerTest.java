package com.krishinova.backend.controller;

import com.krishinova.backend.dto.response.FarmResponse;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.IrrigationType;
import com.krishinova.backend.enums.LandUnit;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.enums.SoilType;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.UserRepository;
import com.krishinova.backend.security.CustomAccessDeniedHandler;
import com.krishinova.backend.security.CustomAuthenticationEntryPoint;
import com.krishinova.backend.security.JwtAuthenticationFilter;
import com.krishinova.backend.security.JwtService;
import com.krishinova.backend.security.SecurityConfig;
import com.krishinova.backend.service.FarmService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FarmController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        JwtService.class
})
class FarmControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private FarmService farmService;

    @MockitoBean
    private UserRepository userRepository;

    private FarmResponse sampleFarm() {
        FarmResponse response = new FarmResponse();
        response.setId(10L);
        response.setFarmName("Green Valley Plot");
        response.setLandArea(3.5);
        response.setLandUnit(LandUnit.ACRE);
        response.setSoilType(SoilType.ALLUVIAL);
        response.setIrrigationType(IrrigationType.CANAL);
        response.setState("Odisha");
        response.setDistrict("Ganjam");
        response.setVillage("Brahmapur");
        response.setFarmerId(1L);
        response.setFarmerName("Demo Farmer");
        return response;
    }

    private String validFarmerToken(String email) {
        User entity = new User();
        entity.setId(1L);
        entity.setEmail(email);
        entity.setRole(Role.FARMER);
        entity.setActive(true);
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(entity));
        return jwtService.generateToken(entity);
    }

    @Test
    void createFarm_returns201() throws Exception {
        String token = validFarmerToken("farmer@example.com");
        when(farmService.createFarm(eq("farmer@example.com"), any())).thenReturn(sampleFarm());

        String payload = """
                {
                  "farmName": "Green Valley Plot",
                  "landArea": 3.5,
                  "landUnit": "ACRE",
                  "soilType": "ALLUVIAL",
                  "irrigationType": "CANAL",
                  "state": "Odisha",
                  "district": "Ganjam",
                  "village": "Brahmapur"
                }
                """;

        mockMvc.perform(post("/api/farms")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(10))
                .andExpect(jsonPath("$.data.farmerId").value(1));
    }

    @Test
    void createFarm_returns400_whenLandAreaZeroOrFieldsMissing() throws Exception {
        String token = validFarmerToken("farmer@example.com");
        String invalidPayload = """
                {
                  "farmName": "",
                  "landArea": 0,
                  "landUnit": "ACRE",
                  "soilType": "ALLUVIAL",
                  "irrigationType": "CANAL",
                  "state": "",
                  "district": "Ganjam",
                  "village": "Brahmapur"
                }
                """;

        mockMvc.perform(post("/api/farms")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errors.farmName").exists())
                .andExpect(jsonPath("$.errors.landArea").exists())
                .andExpect(jsonPath("$.errors.state").exists());
    }

    @Test
    void createFarm_returns401_whenTokenMissing() throws Exception {
        String payload = """
                {
                  "farmName": "Green Valley Plot",
                  "landArea": 3.5,
                  "landUnit": "ACRE",
                  "soilType": "ALLUVIAL",
                  "irrigationType": "CANAL",
                  "state": "Odisha",
                  "district": "Ganjam",
                  "village": "Brahmapur"
                }
                """;

        mockMvc.perform(post("/api/farms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void getMyFarms_returns200() throws Exception {
        String token = validFarmerToken("farmer@example.com");
        when(farmService.getMyFarms("farmer@example.com")).thenReturn(List.of(sampleFarm()));

        mockMvc.perform(get("/api/farms")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].farmName").value("Green Valley Plot"));
    }

    @Test
    void getFarmById_returns404_whenNotFoundOrNotOwned() throws Exception {
        String token = validFarmerToken("other@example.com");
        when(farmService.getFarmById("other@example.com", 10L))
                .thenThrow(new ResourceNotFoundException("Farm not found"));

        mockMvc.perform(get("/api/farms/10")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void updateFarm_returns200() throws Exception {
        String token = validFarmerToken("farmer@example.com");
        when(farmService.updateFarm(eq("farmer@example.com"), eq(10L), any())).thenReturn(sampleFarm());

        String payload = """
                {
                  "farmName": "Green Valley Plot",
                  "landArea": 3.5,
                  "landUnit": "ACRE",
                  "soilType": "ALLUVIAL",
                  "irrigationType": "CANAL",
                  "state": "Odisha",
                  "district": "Ganjam",
                  "village": "Brahmapur"
                }
                """;

        mockMvc.perform(put("/api/farms/10")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(10));
    }

    @Test
    void deleteFarm_returns200() throws Exception {
        String token = validFarmerToken("farmer@example.com");
        doNothing().when(farmService).deleteFarm("farmer@example.com", 10L);

        mockMvc.perform(delete("/api/farms/10")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Farm deleted successfully"));
    }
}
