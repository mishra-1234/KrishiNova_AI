package com.krishinova.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.repository.UserRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RiceDiseaseIntegrationTest {

    private static final HttpServer MOCK_PYTHON_SERVER;
    private static final AtomicInteger MOCK_STATUS = new AtomicInteger(200);
    private static final AtomicReference<String> MOCK_BODY = new AtomicReference<>("");
    private static final AtomicReference<String> LAST_MULTIPART_BODY = new AtomicReference<>("");
    private static final AtomicBoolean DROP_CONNECTION = new AtomicBoolean(false);

    static {
        try {
            MOCK_PYTHON_SERVER = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            MOCK_PYTHON_SERVER.createContext("/api/v1/rice-disease/predict", exchange -> {
                byte[] reqBytes = exchange.getRequestBody().readAllBytes();
                LAST_MULTIPART_BODY.set(new String(reqBytes, StandardCharsets.ISO_8859_1));
                if (DROP_CONNECTION.get()) {
                    exchange.close();
                    return;
                }
                byte[] respBytes = MOCK_BODY.get().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(MOCK_STATUS.get(), respBytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(respBytes);
                }
            });
            MOCK_PYTHON_SERVER.start();
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    @DynamicPropertySource
    static void registerAiProps(DynamicPropertyRegistry registry) {
        registry.add("app.ai.rice-disease.enabled", () -> "true");
        registry.add("app.ai.rice-disease.base-url",
                () -> "http://127.0.0.1:" + MOCK_PYTHON_SERVER.getAddress().getPort());
        registry.add("app.ai.rice-disease.read-timeout-ms", () -> "3000");
    }

    @AfterAll
    static void stopMockServer() {
        MOCK_PYTHON_SERVER.stop(0);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void resetMockResponse() {
        DROP_CONNECTION.set(false);
        MOCK_STATUS.set(200);
        LAST_MULTIPART_BODY.set("");
        MOCK_BODY.set("""
                {
                  "success": true,
                  "predicted_disease": "Leaf Blast",
                  "confidence": 0.9145,
                  "top_3_predictions": [
                    { "disease": "Leaf Blast", "confidence": 0.9145 },
                    { "disease": "Brown Spot", "confidence": 0.0620 },
                    { "disease": "Healthy", "confidence": 0.0140 }
                  ],
                  "model_version": "mobilenetv2-rice-1.0",
                  "warning": "Softmax confidence reflects relative similarity across trained classes."
                }
                """);
    }

    private String registerAndLoginFarmer(String email, String phone) throws Exception {
        String registerPayload = String.format("""
                {
                  "fullName": "Rice Test Farmer",
                  "email": "%s",
                  "phone": "%s",
                  "password": "password123",
                  "state": "Odisha",
                  "district": "Cuttack",
                  "village": "Salipur"
                }
                """, email, phone);
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated());

        return loginToken(email, "password123");
    }

    private String loginToken(String email, String password) throws Exception {
        String payload = String.format("""
                { "email": "%s", "password": "%s" }
                """, email, password);
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("accessToken").asText();
    }

    private User seedAdmin(String email, String phone) {
        User admin = new User();
        admin.setFullName("Rice Test Admin");
        admin.setEmail(email);
        admin.setPhone(phone);
        admin.setPassword("adminPass123");
        admin.setState("Odisha");
        admin.setDistrict("Khordha");
        admin.setVillage("Bhubaneswar");
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        return userRepository.save(admin);
    }

    private MockMultipartFile validPngFile() {
        return new MockMultipartFile(
                "file",
                "rice_leaf.png",
                "image/png",
                new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x11}
        );
    }

    @Test
    void predictRiceDisease_endToEndFlowSecurityValidationAndErrors() throws Exception {
        String farmerToken = registerAndLoginFarmer("rice.farmer@example.com", "9812345601");
        seedAdmin("rice.admin@example.com", "9812345602");
        String adminToken = loginToken("rice.admin@example.com", "adminPass123");

        // 1. Unauthenticated rejected -> 401
        mockMvc.perform(multipart("/api/disease/rice/predict").file(validPngFile()))
                .andExpect(status().isUnauthorized());

        // 2. ADMIN role rejected -> 403
        mockMvc.perform(multipart("/api/disease/rice/predict")
                        .file(validPngFile())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());

        // 3. Invalid extension / MIME rejected before forwarding -> 400
        MockMultipartFile textFile = new MockMultipartFile(
                "file", "bad.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/disease/rice/predict")
                        .file(textFile)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        // 4. Oversized file (>5 MB) rejected -> 400
        byte[] oversized = new byte[5 * 1024 * 1024 + 1];
        oversized[0] = (byte) 0xFF;
        oversized[1] = (byte) 0xD8;
        oversized[2] = (byte) 0xFF;
        MockMultipartFile tooBig = new MockMultipartFile("file", "huge.jpg", "image/jpeg", oversized);
        mockMvc.perform(multipart("/api/disease/rice/predict")
                        .file(tooBig)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("5 MB")));

        // 5. Valid FARMER upload succeeds via HTTP client -> 200
        mockMvc.perform(multipart("/api/disease/rice/predict")
                        .file(validPngFile())
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.predictedDisease").value("Leaf Blast"))
                .andExpect(jsonPath("$.data.confidence").value(0.9145))
                .andExpect(jsonPath("$.data.top3Predictions.length()").value(3))
                .andExpect(jsonPath("$.data.modelVersion").value("mobilenetv2-rice-1.0"))
                .andExpect(jsonPath("$.data.warning", containsString("Softmax")));

        assertTrue(LAST_MULTIPART_BODY.get().contains("name=\"file\""));
        assertTrue(LAST_MULTIPART_BODY.get().contains("filename=\"rice_leaf.png\""));

        // 6. Python connection failure -> 503
        DROP_CONNECTION.set(true);
        mockMvc.perform(multipart("/api/disease/rice/predict")
                        .file(validPngFile())
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.success").value(false));
    }
}
