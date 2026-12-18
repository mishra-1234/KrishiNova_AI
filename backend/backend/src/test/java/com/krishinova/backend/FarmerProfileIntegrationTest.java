package com.krishinova.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FarmerProfileIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void registerLoginGetAndUpdateProfile_endToEndWithPostgreSqlAndJwt() throws Exception {
        String registerFarmerA = """
                {
                  "fullName": "Integration Farmer A",
                  "email": "integration.farmer.a@example.com",
                  "phone": "9123456780",
                  "password": "password123",
                  "state": "Odisha",
                  "district": "Ganjam",
                  "village": "Brahmapur"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerFarmerA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.user.role").value("FARMER"))
                .andExpect(jsonPath("$.user.password").doesNotExist());

        String loginFarmerA = """
                {
                  "email": "integration.farmer.a@example.com",
                  "password": "password123"
                }
                """;

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginFarmerA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.expiresIn").value(86400))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.user.email").value("integration.farmer.a@example.com"))
                .andExpect(jsonPath("$.data.user.password").doesNotExist())
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = loginJson.get("data").get("accessToken").asText();

        mockMvc.perform(get("/api/farmer/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.farmer.fullName").value("Integration Farmer A"))
                .andExpect(jsonPath("$.farmer.phone").value("9123456780"))
                .andExpect(jsonPath("$.farmer.password").doesNotExist());

        String updatePayload = """
                {
                  "fullName": "Updated Farmer A",
                  "phone": "9123456781",
                  "state": "Odisha",
                  "district": "Khordha",
                  "village": "Jatni",
                  "email": "hijack@example.com",
                  "role": "ADMIN",
                  "password": "changed123"
                }
                """;

        mockMvc.perform(put("/api/farmer/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.farmer.fullName").value("Updated Farmer A"))
                .andExpect(jsonPath("$.farmer.phone").value("9123456781"))
                .andExpect(jsonPath("$.farmer.district").value("Khordha"))
                .andExpect(jsonPath("$.farmer.village").value("Jatni"))
                .andExpect(jsonPath("$.farmer.email").value("integration.farmer.a@example.com"))
                .andExpect(jsonPath("$.farmer.role").value("FARMER"))
                .andExpect(jsonPath("$.farmer.password").doesNotExist());

        // Verify password was not modified by PUT /api/farmer/profile
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginFarmerA))
                .andExpect(status().isOk());

        // Register Farmer B and verify Farmer A cannot update to Farmer B's phone number
        String registerFarmerB = """
                {
                  "fullName": "Integration Farmer B",
                  "email": "integration.farmer.b@example.com",
                  "phone": "9123456782",
                  "password": "password123",
                  "state": "Odisha",
                  "district": "Cuttack",
                  "village": "Athagarh"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerFarmerB))
                .andExpect(status().isCreated());

        String duplicatePhonePayload = """
                {
                  "fullName": "Updated Farmer A",
                  "phone": "9123456782",
                  "state": "Odisha",
                  "district": "Khordha",
                  "village": "Jatni"
                }
                """;

        mockMvc.perform(put("/api/farmer/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicatePhonePayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Phone number already registered"));
    }
}
