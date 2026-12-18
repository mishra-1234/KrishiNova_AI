package com.krishinova.backend.controller;

import com.krishinova.backend.dto.response.FarmerProfileResponse;
import com.krishinova.backend.dto.response.UserResponse;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.exception.DuplicateResourceException;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.UserRepository;
import com.krishinova.backend.security.CustomAccessDeniedHandler;
import com.krishinova.backend.security.CustomAuthenticationEntryPoint;
import com.krishinova.backend.security.JwtAuthenticationFilter;
import com.krishinova.backend.security.JwtService;
import com.krishinova.backend.security.SecurityConfig;
import com.krishinova.backend.service.FarmerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FarmerController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        JwtService.class
})
class FarmerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private FarmerService farmerService;

    @MockitoBean
    private UserRepository userRepository;

    private UserResponse sampleFarmer() {
        UserResponse user = new UserResponse();
        user.setId(1L);
        user.setFullName("Dibyajeet Mishra");
        user.setEmail("farmer@example.com");
        user.setPhone("9876543210");
        user.setState("Odisha");
        user.setDistrict("Ganjam");
        user.setVillage("Brahmapur");
        user.setRole(Role.FARMER);
        user.setActive(true);
        return user;
    }

    private String validFarmerToken() {
        User entity = new User();
        entity.setId(1L);
        entity.setEmail("farmer@example.com");
        entity.setRole(Role.FARMER);
        entity.setActive(true);
        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(entity));
        return jwtService.generateToken(entity);
    }

    @Test
    void getProfile_returns200AndExcludesPassword() throws Exception {
        String token = validFarmerToken();
        when(farmerService.getProfile("farmer@example.com"))
                .thenReturn(new FarmerProfileResponse(true, "Farmer profile fetched successfully", sampleFarmer()));

        mockMvc.perform(get("/api/farmer/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.farmer.email").value("farmer@example.com"))
                .andExpect(jsonPath("$.farmer.password").doesNotExist());
    }

    @Test
    void getProfile_returns404_whenUserNotFoundInService() throws Exception {
        String token = validFarmerToken();
        when(farmerService.getProfile("farmer@example.com"))
                .thenThrow(new ResourceNotFoundException("Farmer not found"));

        mockMvc.perform(get("/api/farmer/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Farmer not found"));
    }

    @Test
    void getProfile_returns401_whenTokenMissing() throws Exception {
        mockMvc.perform(get("/api/farmer/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void updateProfile_returns200AndExcludesPassword() throws Exception {
        String token = validFarmerToken();
        UserResponse updated = sampleFarmer();
        updated.setFullName("Dibyajeet Kumar Mishra");
        updated.setDistrict("Khordha");

        when(farmerService.updateProfile(eq("farmer@example.com"), any()))
                .thenReturn(new FarmerProfileResponse(true, "Farmer profile updated successfully", updated));

        String payload = """
                {
                  "fullName": "Dibyajeet Kumar Mishra",
                  "phone": "9876543210",
                  "state": "Odisha",
                  "district": "Khordha",
                  "village": "Brahmapur",
                  "email": "attacker@example.com",
                  "role": "ADMIN",
                  "password": "hacked"
                }
                """;

        mockMvc.perform(put("/api/farmer/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.farmer.fullName").value("Dibyajeet Kumar Mishra"))
                .andExpect(jsonPath("$.farmer.email").value("farmer@example.com"))
                .andExpect(jsonPath("$.farmer.role").value("FARMER"))
                .andExpect(jsonPath("$.farmer.password").doesNotExist())
                .andExpect(content().string(not(containsString("hacked"))));
    }

    @Test
    void updateProfile_returns409_whenPhoneDuplicate() throws Exception {
        String token = validFarmerToken();
        when(farmerService.updateProfile(eq("farmer@example.com"), any()))
                .thenThrow(new DuplicateResourceException("Phone number already registered"));

        String payload = """
                {
                  "fullName": "Dibyajeet Mishra",
                  "phone": "9999999999",
                  "state": "Odisha",
                  "district": "Ganjam",
                  "village": "Brahmapur"
                }
                """;

        mockMvc.perform(put("/api/farmer/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Phone number already registered"));
    }

    @Test
    void updateProfile_returns400_whenValidationFails() throws Exception {
        String token = validFarmerToken();
        String payload = """
                {
                  "fullName": "",
                  "phone": "12345",
                  "state": "",
                  "district": "Ganjam",
                  "village": "Brahmapur"
                }
                """;

        mockMvc.perform(put("/api/farmer/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errors.fullName").exists())
                .andExpect(jsonPath("$.errors.phone").exists())
                .andExpect(jsonPath("$.errors.state").exists());
    }
}
