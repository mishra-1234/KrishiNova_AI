package com.krishinova.backend.controller;

import com.krishinova.backend.dto.response.RiceDiseasePredictionResponse;
import com.krishinova.backend.dto.response.RiceDiseasePredictionResponse.DiseaseCandidate;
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
import com.krishinova.backend.service.DiseaseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DiseaseController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        JwtService.class
})
class DiseaseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private DiseaseService diseaseService;

    @MockitoBean
    private UserRepository userRepository;

    private String tokenFor(Long id, String email, Role role) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setRole(role);
        user.setActive(true);
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        return jwtService.generateToken(user);
    }

    private MockMultipartFile validJpegFile() {
        return new MockMultipartFile(
                "file",
                "rice_leaf.jpg",
                "image/jpeg",
                new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10}
        );
    }

    @Test
    void predictRiceDisease_returns401_whenUnauthenticated() throws Exception {
        mockMvc.perform(multipart("/api/disease/rice/predict").file(validJpegFile()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void predictRiceDisease_returns401_whenJwtInvalid() throws Exception {
        mockMvc.perform(multipart("/api/disease/rice/predict")
                        .file(validJpegFile())
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void predictRiceDisease_returns403_forAdminRole() throws Exception {
        String adminToken = tokenFor(10L, "admin@krishinova.com", Role.ADMIN);

        mockMvc.perform(multipart("/api/disease/rice/predict")
                        .file(validJpegFile())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void predictRiceDisease_returns200WithStructuredPrediction_forFarmer() throws Exception {
        String farmerToken = tokenFor(20L, "farmer@krishinova.com", Role.FARMER);
        RiceDiseasePredictionResponse prediction = new RiceDiseasePredictionResponse(
                true,
                "Bacterial Leaf Blight",
                0.8842,
                List.of(
                        new DiseaseCandidate("Bacterial Leaf Blight", 0.8842),
                        new DiseaseCandidate("Brown Spot", 0.0811),
                        new DiseaseCandidate("Healthy", 0.0215)
                ),
                "mobilenetv2-v1",
                "Advisory notice: verify visually in the field."
        );
        when(diseaseService.predictRiceDisease(eq("farmer@krishinova.com"), any()))
                .thenReturn(prediction);

        mockMvc.perform(multipart("/api/disease/rice/predict")
                        .file(validJpegFile())
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.success").value(true))
                .andExpect(jsonPath("$.data.predictedDisease").value("Bacterial Leaf Blight"))
                .andExpect(jsonPath("$.data.confidence").value(0.8842))
                .andExpect(jsonPath("$.data.top3Predictions.length()").value(3))
                .andExpect(jsonPath("$.data.top3Predictions[0].disease").value("Bacterial Leaf Blight"))
                .andExpect(jsonPath("$.data.modelVersion").value("mobilenetv2-v1"))
                .andExpect(jsonPath("$.data.warning").value("Advisory notice: verify visually in the field."));
    }

    @Test
    void predictRiceDisease_returns400_whenFilePartMissing() throws Exception {
        String farmerToken = tokenFor(20L, "farmer@krishinova.com", Role.FARMER);

        mockMvc.perform(multipart("/api/disease/rice/predict")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void predictRiceDisease_returns415_whenNonMultipartContentTypeSent() throws Exception {
        String farmerToken = tokenFor(20L, "farmer@krishinova.com", Role.FARMER);

        mockMvc.perform(post("/api/disease/rice/predict")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void predictRiceDisease_returns400_whenServiceRejectsInvalidUpload() throws Exception {
        String farmerToken = tokenFor(20L, "farmer@krishinova.com", Role.FARMER);
        when(diseaseService.predictRiceDisease(eq("farmer@krishinova.com"), any()))
                .thenThrow(new BadRequestException("Unsupported image type. Allowed types: JPG, JPEG, PNG, WEBP"));

        MockMultipartFile txtFile = new MockMultipartFile("file", "notes.txt", "text/plain", "abc".getBytes());
        mockMvc.perform(multipart("/api/disease/rice/predict")
                        .file(txtFile)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Unsupported image type. Allowed types: JPG, JPEG, PNG, WEBP"));
    }

    @Test
    void predictRiceDisease_returns503_whenPythonServiceUnavailable() throws Exception {
        String farmerToken = tokenFor(20L, "farmer@krishinova.com", Role.FARMER);
        when(diseaseService.predictRiceDisease(eq("farmer@krishinova.com"), any()))
                .thenThrow(new ServiceUnavailableException("Rice leaf disease AI service is unreachable or timed out."));

        mockMvc.perform(multipart("/api/disease/rice/predict")
                        .file(validJpegFile())
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.success").value(false));
    }
}
