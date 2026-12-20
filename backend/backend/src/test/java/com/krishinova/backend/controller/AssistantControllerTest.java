package com.krishinova.backend.controller;

import com.krishinova.backend.dto.response.AssistantMessageResponse;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.exception.RateLimitException;
import com.krishinova.backend.exception.ServiceUnavailableException;
import com.krishinova.backend.repository.UserRepository;
import com.krishinova.backend.security.CustomAccessDeniedHandler;
import com.krishinova.backend.security.CustomAuthenticationEntryPoint;
import com.krishinova.backend.security.JwtAuthenticationFilter;
import com.krishinova.backend.security.JwtService;
import com.krishinova.backend.security.SecurityConfig;
import com.krishinova.backend.service.AssistantService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AssistantController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        JwtService.class
})
class AssistantControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AssistantService assistantService;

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

    private AssistantMessageResponse sampleReply(String lang, String msg, String reply) {
        AssistantMessageResponse response = new AssistantMessageResponse();
        response.setId(1L);
        response.setLanguage(lang);
        response.setUserMessage(msg);
        response.setAssistantReply(reply);
        response.setProviderSource("GOOGLE_GEMINI");
        response.setCreatedAt(LocalDateTime.now());
        return response;
    }

    @Test
    void chat_returns401_whenUnauthenticatedOrInvalidToken() throws Exception {
        mockMvc.perform(post("/api/assistant/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"How to grow paddy?\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/assistant/chat")
                        .header("Authorization", "Bearer invalid.jwt.token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"How to grow paddy?\"}"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(assistantService);
    }

    @Test
    void chat_returns201_forAuthorizedFarmerAndAdmin() throws Exception {
        String farmerToken = tokenFor(10L, "farmer@krishinova.com", Role.FARMER);
        when(assistantService.chat(eq("farmer@krishinova.com"), any()))
                .thenReturn(sampleReply("en", "Which crop is suitable for my soil?", "Share your soil pH and season."));

        mockMvc.perform(post("/api/assistant/chat")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"Which crop is suitable for my soil?\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Assistant response generated successfully"))
                .andExpect(jsonPath("$.data.assistantReply").value("Share your soil pH and season."))
                .andExpect(jsonPath("$.data.providerSource").value("GOOGLE_GEMINI"));

        String adminToken = tokenFor(20L, "admin@krishinova.com", Role.ADMIN);
        when(assistantService.chat(eq("admin@krishinova.com"), any()))
                .thenReturn(sampleReply("hi", "धान की खेती कैसे करें?", "उचित जल निकासी और मिट्टी की जांच से शुरुआत करें।"));

        mockMvc.perform(post("/api/assistant/chat")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"धान की खेती कैसे करें?\", \"language\": \"hi\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.language").value("hi"));
    }

    @Test
    void chat_validatesEmptyNullAndOverlongMessages() throws Exception {
        String farmerToken = tokenFor(10L, "farmer@krishinova.com", Role.FARMER);

        mockMvc.perform(post("/api/assistant/chat")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(post("/api/assistant/chat")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        String overlong = "a".repeat(2001);
        mockMvc.perform(post("/api/assistant/chat")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"" + overlong + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        verifyNoInteractions(assistantService);
    }

    @Test
    void chat_returns503And429_onGeminiFailureAndQuotaExceeded() throws Exception {
        String farmerToken = tokenFor(10L, "farmer@krishinova.com", Role.FARMER);

        when(assistantService.chat(eq("farmer@krishinova.com"), any()))
                .thenThrow(new ServiceUnavailableException("Google Gemini API is currently unavailable."));
        mockMvc.perform(post("/api/assistant/chat")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"Soil NPK advice\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.success").value(false));

        when(assistantService.chat(eq("farmer@krishinova.com"), any()))
                .thenThrow(new RateLimitException("Google Gemini API quota exceeded."));
        mockMvc.perform(post("/api/assistant/chat")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"Soil NPK advice\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.success").value(false));
    }
}
