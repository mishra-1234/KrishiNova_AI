package com.krishinova.backend;

import com.krishinova.backend.config.GovernmentMandiProperties;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.repository.UserRepository;
import com.krishinova.backend.security.JwtService;
import com.krishinova.backend.service.provider.GovernmentMandiProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = {
        "MANDI_API_KEY=env-bound-test-key-secret",
        "MANDI_RESOURCE_ID=9ef84268-d588-465a-a308-a864a43d0070",
        "MANDI_API_BASE_URL=https://api.data.gov.in/resource"
})
class GovernmentMandiConfigIntegrationTest {

    @Autowired
    private GovernmentMandiProperties mandiProperties;

    @Autowired
    private GovernmentMandiProvider mandiProvider;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void environmentVariables_bindCorrectlyAndStatusNeverExposesSecret() throws Exception {
        assertTrue(mandiProperties.isConfigured());
        assertTrue(mandiProperties.isApiKeyConfigured());
        assertEquals("9ef84268-d588-465a-a308-a864a43d0070", mandiProvider.getResourceId());
        assertEquals("https://api.data.gov.in/resource", mandiProvider.getBaseUrl());
        assertTrue(mandiProvider.isConfigured());

        User farmer = new User();
        farmer.setFullName("Status Farmer");
        farmer.setEmail("status.mandi@example.com");
        farmer.setPhone("9811112233");
        farmer.setPassword("password123");
        farmer.setState("Odisha");
        farmer.setDistrict("Puri");
        farmer.setVillage("Pipili");
        farmer.setRole(Role.FARMER);
        farmer.setActive(true);
        userRepository.save(farmer);

        String token = jwtService.generateToken(farmer);

        mockMvc.perform(get("/api/mandi-prices/status")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.configured").value(true))
                .andExpect(jsonPath("$.data.apiKeyConfigured").value(true))
                .andExpect(jsonPath("$.data.resourceId").value("9ef84268-d588-465a-a308-a864a43d0070"))
                .andExpect(content().string(not(containsString("env-bound-test-key-secret"))));
    }
}
