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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FarmIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String registerAndLogin(String fullName, String email, String phone) throws Exception {
        String registerPayload = String.format("""
                {
                  "fullName": "%s",
                  "email": "%s",
                  "phone": "%s",
                  "password": "password123",
                  "state": "Odisha",
                  "district": "Ganjam",
                  "village": "Brahmapur"
                }
                """, fullName, email, phone);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated());

        String loginPayload = String.format("""
                {
                  "email": "%s",
                  "password": "password123"
                }
                """, email);

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("data")
                .get("accessToken")
                .asText();
    }

    @Test
    void farmCrudAndOwnershipIsolation_endToEndWithPostgreSqlAndJwt() throws Exception {
        String tokenA = registerAndLogin("Farm Owner A", "farm.owner.a@example.com", "9234567890");
        String tokenB = registerAndLogin("Farm Owner B", "farm.owner.b@example.com", "9234567891");

        String createFarmPayload = """
                {
                  "farmName": "Riverfront Acreage",
                  "landArea": 4.25,
                  "landUnit": "ACRE",
                  "soilType": "ALLUVIAL",
                  "irrigationType": "CANAL",
                  "state": "Odisha",
                  "district": "Ganjam",
                  "village": "Brahmapur",
                  "farmerId": 9999
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/farms")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createFarmPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.farmName").value("Riverfront Acreage"))
                .andExpect(jsonPath("$.data.farmerName").value("Farm Owner A"))
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long farmId = createdJson.get("data").get("id").asLong();

        // Owner A sees their farm
        mockMvc.perform(get("/api/farms")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(farmId));

        mockMvc.perform(get("/api/farms/" + farmId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(farmId));

        // Owner B cannot list, view, update, or delete Owner A's farm
        mockMvc.perform(get("/api/farms")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(get("/api/farms/" + farmId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        String updatePayload = """
                {
                  "farmName": "Updated Farm",
                  "landArea": 2.0,
                  "landUnit": "HECTARE",
                  "soilType": "LOAMY",
                  "irrigationType": "DRIP",
                  "state": "Odisha",
                  "district": "Khordha",
                  "village": "Jatni"
                }
                """;

        mockMvc.perform(put("/api/farms/" + farmId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/farms/" + farmId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Owner A updates their farm
        mockMvc.perform(put("/api/farms/" + farmId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.farmName").value("Updated Farm"))
                .andExpect(jsonPath("$.data.landUnit").value("HECTARE"))
                .andExpect(jsonPath("$.data.soilType").value("LOAMY"))
                .andExpect(jsonPath("$.data.irrigationType").value("DRIP"));

        // Invalid land area is rejected
        String invalidAreaPayload = """
                {
                  "farmName": "Bad Farm",
                  "landArea": -1.5,
                  "landUnit": "ACRE",
                  "soilType": "RED",
                  "irrigationType": "RAINFED",
                  "state": "Odisha",
                  "district": "Ganjam",
                  "village": "Brahmapur"
                }
                """;

        mockMvc.perform(post("/api/farms")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidAreaPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.landArea").exists());

        // Owner A deletes their farm, then GET returns 404
        mockMvc.perform(delete("/api/farms/" + farmId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/api/farms/" + farmId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound());
    }
}
