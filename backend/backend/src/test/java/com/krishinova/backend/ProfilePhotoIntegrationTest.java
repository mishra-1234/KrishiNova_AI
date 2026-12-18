package com.krishinova.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.repository.UserRepository;
import com.krishinova.backend.security.JwtService;
import com.krishinova.backend.service.ProfilePhotoStorageService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = "app.storage.profile-photo-upload-dir=target/test-uploads/profile-photos")
class ProfilePhotoIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ProfilePhotoStorageService photoStorageService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @AfterEach
    void cleanupTestUploadDirectory() throws Exception {
        Path root = photoStorageService.getUploadRoot();
        if (Files.exists(root)) {
            try (Stream<Path> walk = Files.walk(root)) {
                walk.sorted(Comparator.reverseOrder())
                        .filter(p -> !p.equals(root))
                        .forEach(p -> {
                            try {
                                Files.deleteIfExists(p);
                            } catch (Exception ignored) {
                            }
                        });
            }
        }
    }

    private byte[] pngBytes(byte variant) {
        return new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, variant};
    }

    private byte[] jpegBytes(byte variant) {
        return new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, variant, 0x42};
    }

    private String loginAndExtractToken(String email, String password) throws Exception {
        String payload = """
                {
                  "email": "%s",
                  "password": "%s"
                }
                """.formatted(email, password);
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("data").get("accessToken").asText();
    }

    @Test
    void registerWithPhoto_loginRetrieveUpdateAndRemove_worksEndToEnd() throws Exception {
        byte[] initialPng = pngBytes((byte) 0x11);
        MockMultipartFile photoPart = new MockMultipartFile("photo", "farmer-face.png", "image/png", initialPng);

        mockMvc.perform(multipart("/api/auth/register")
                        .file(photoPart)
                        .param("fullName", "Photo Farmer One")
                        .param("email", "photo.farmer.one@example.com")
                        .param("phone", "9811111101")
                        .param("password", "secret123")
                        .param("state", "Odisha")
                        .param("district", "Ganjam")
                        .param("village", "Chhatrapur"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.user.profilePhotoUrl").value(startsWith("/api/farmer/profile/photo?v=")))
                .andExpect(jsonPath("$.user.password").doesNotExist());

        User savedUser = userRepository.findByEmail("photo.farmer.one@example.com").orElseThrow();
        String initialStoredFile = savedUser.getProfilePhotoFile();
        assertNotNull(initialStoredFile);
        assertFalse(initialStoredFile.contains("\\"));
        assertFalse(initialStoredFile.contains("/"));
        assertTrue(Files.exists(photoStorageService.getUploadRoot().resolve(initialStoredFile)));

        // Login returns profilePhotoUrl & photo retrieval returns uploaded image bytes
        String loginBody = """
                {
                  "email": "photo.farmer.one@example.com",
                  "password": "secret123"
                }
                """;
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.profilePhotoUrl").value(startsWith("/api/farmer/profile/photo?v=")))
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = loginJson.get("data").get("accessToken").asText();
        String firstPhotoUrl = loginJson.get("data").get("user").get("profilePhotoUrl").asText();

        mockMvc.perform(get("/api/farmer/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.farmer.profilePhotoUrl").value(firstPhotoUrl));

        byte[] fetchedInitial = mockMvc.perform(get("/api/farmer/profile/photo")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        assertArrayEquals(initialPng, fetchedInitial);

        // Update/replace profile photo via PUT /api/farmer/profile/photo
        byte[] replacementJpg = jpegBytes((byte) 0x77);
        MockMultipartFile replacePart = new MockMultipartFile("photo", "updated.jpg", "image/jpeg", replacementJpg);

        MvcResult updateResult = mockMvc.perform(multipart(HttpMethod.PUT, "/api/farmer/profile/photo")
                        .file(replacePart)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.farmer.profilePhotoUrl").value(startsWith("/api/farmer/profile/photo?v=")))
                .andReturn();

        String updatedPhotoUrl = objectMapper.readTree(updateResult.getResponse().getContentAsString())
                .get("farmer").get("profilePhotoUrl").asText();
        assertNotEquals(firstPhotoUrl, updatedPhotoUrl);

        User reloadedAfterUpdate = userRepository.findByEmail("photo.farmer.one@example.com").orElseThrow();
        assertFalse(Files.exists(photoStorageService.getUploadRoot().resolve(initialStoredFile)));
        assertTrue(Files.exists(photoStorageService.getUploadRoot().resolve(reloadedAfterUpdate.getProfilePhotoFile())));

        byte[] fetchedUpdated = mockMvc.perform(get("/api/farmer/profile/photo")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        assertArrayEquals(replacementJpg, fetchedUpdated);

        // Re-login still exposes updated photo
        String freshToken = loginAndExtractToken("photo.farmer.one@example.com", "secret123");
        mockMvc.perform(get("/api/auth/profile")
                        .header("Authorization", "Bearer " + freshToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.profilePhotoUrl").value(updatedPhotoUrl));

        // Remove photo cleanly
        mockMvc.perform(delete("/api/farmer/profile/photo")
                        .header("Authorization", "Bearer " + freshToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.farmer.profilePhotoUrl").value(nullValue()));

        User reloadedAfterDelete = userRepository.findByEmail("photo.farmer.one@example.com").orElseThrow();
        assertNull(reloadedAfterDelete.getProfilePhotoFile());

        mockMvc.perform(get("/api/farmer/profile/photo")
                        .header("Authorization", "Bearer " + freshToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void registerWithoutPhoto_succeedsAndPhotoEndpointReturns404() throws Exception {
        mockMvc.perform(multipart("/api/auth/register")
                        .param("fullName", "No Photo Farmer")
                        .param("email", "nophoto.farmer@example.com")
                        .param("phone", "9811111102")
                        .param("password", "secret123")
                        .param("state", "Odisha")
                        .param("district", "Cuttack")
                        .param("village", "Salepur"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.user.profilePhotoUrl").value(nullValue()));

        String token = loginAndExtractToken("nophoto.farmer@example.com", "secret123");

        mockMvc.perform(get("/api/farmer/profile/photo")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidFileTypeAndOversizedPhoto_areRejectedWith400() throws Exception {
        mockMvc.perform(multipart("/api/auth/register")
                        .file(new MockMultipartFile("photo", "bad.txt", "text/plain", "not-an-image".getBytes(StandardCharsets.UTF_8)))
                        .param("fullName", "Invalid Photo Farmer")
                        .param("email", "badphoto.farmer@example.com")
                        .param("phone", "9811111103")
                        .param("password", "secret123")
                        .param("state", "Odisha")
                        .param("district", "Puri")
                        .param("village", "Pipili"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message", containsString("Unsupported image type")));

        assertFalse(userRepository.existsByEmail("badphoto.farmer@example.com"));

        // Register cleanly without photo, then test invalid type + >5MB on profile upload endpoint
        mockMvc.perform(multipart("/api/auth/register")
                        .param("fullName", "Validation Farmer")
                        .param("email", "validation.farmer@example.com")
                        .param("phone", "9811111104")
                        .param("password", "secret123")
                        .param("state", "Odisha")
                        .param("district", "Puri")
                        .param("village", "Pipili"))
                .andExpect(status().isCreated());

        String token = loginAndExtractToken("validation.farmer@example.com", "secret123");

        mockMvc.perform(multipart("/api/farmer/profile/photo")
                        .file(new MockMultipartFile("photo", "fake.jpg", "image/jpeg", "fake-body".getBytes(StandardCharsets.UTF_8)))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        byte[] oversized = new byte[(int) ProfilePhotoStorageService.MAX_FILE_SIZE_BYTES + 1];
        oversized[0] = (byte) 0xFF;
        oversized[1] = (byte) 0xD8;
        oversized[2] = (byte) 0xFF;

        mockMvc.perform(multipart("/api/farmer/profile/photo")
                        .file(new MockMultipartFile("photo", "huge.jpg", "image/jpeg", oversized))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message", containsString("5 MB")));
    }

    @Test
    void unauthorizedRoleAndCrossFarmerIsolation_areEnforced() throws Exception {
        // Unauthorized unauthenticated requests return 401
        mockMvc.perform(multipart("/api/farmer/profile/photo")
                        .file(new MockMultipartFile("photo", "a.png", "image/png", pngBytes((byte) 0x01))))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/farmer/profile/photo"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/farmer/profile/photo"))
                .andExpect(status().isUnauthorized());

        // ADMIN role cannot call farmer profile photo endpoint -> 403
        User admin = new User();
        admin.setFullName("Admin Photo Check");
        admin.setEmail("admin.photocheck@example.com");
        admin.setPhone("9811111105");
        admin.setPassword("admin123");
        admin.setState("Odisha");
        admin.setDistrict("Khordha");
        admin.setVillage("Bhubaneswar");
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        userRepository.save(admin);
        String adminToken = jwtService.generateToken(admin);

        mockMvc.perform(multipart("/api/farmer/profile/photo")
                        .file(new MockMultipartFile("photo", "a.png", "image/png", pngBytes((byte) 0x01)))
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());

        // Register Farmer A with Photo A, and Farmer B without photo
        byte[] farmerAPhoto = pngBytes((byte) 0x22);
        mockMvc.perform(multipart("/api/auth/register")
                        .file(new MockMultipartFile("photo", "a.png", "image/png", farmerAPhoto))
                        .param("fullName", "Farmer A")
                        .param("email", "isolation.farmer.a@example.com")
                        .param("phone", "9811111106")
                        .param("password", "secret123")
                        .param("state", "Odisha")
                        .param("district", "Ganjam")
                        .param("village", "Berhampur"))
                .andExpect(status().isCreated());

        User farmerA = userRepository.findByEmail("isolation.farmer.a@example.com").orElseThrow();
        String farmerAPhotoFile = farmerA.getProfilePhotoFile();

        mockMvc.perform(multipart("/api/auth/register")
                        .param("fullName", "Farmer B")
                        .param("email", "isolation.farmer.b@example.com")
                        .param("phone", "9811111107")
                        .param("password", "secret123")
                        .param("state", "Odisha")
                        .param("district", "Cuttack")
                        .param("village", "Banki"))
                .andExpect(status().isCreated());

        String tokenA = loginAndExtractToken("isolation.farmer.a@example.com", "secret123");
        String tokenB = loginAndExtractToken("isolation.farmer.b@example.com", "secret123");

        // Farmer B cannot read Farmer A's photo (Farmer B has none -> 404)
        mockMvc.perform(get("/api/farmer/profile/photo")
                        .param("userId", String.valueOf(farmerA.getId()))
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Farmer B updating photo (even passing farmerId/userId targeting Farmer A) updates ONLY Farmer B
        byte[] farmerBPhoto = jpegBytes((byte) 0x99);
        mockMvc.perform(multipart("/api/farmer/profile/photo")
                        .file(new MockMultipartFile("photo", "b.jpg", "image/jpeg", farmerBPhoto))
                        .param("farmerId", String.valueOf(farmerA.getId()))
                        .param("userId", String.valueOf(farmerA.getId()))
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk());

        User farmerAAfter = userRepository.findByEmail("isolation.farmer.a@example.com").orElseThrow();
        assertNotNull(farmerAAfter.getProfilePhotoFile());
        assertArrayEquals(farmerAPhoto,
                mockMvc.perform(get("/api/farmer/profile/photo")
                                .header("Authorization", "Bearer " + tokenA))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsByteArray());
        assertTrue(Files.exists(photoStorageService.getUploadRoot().resolve(farmerAPhotoFile)));
    }
}
