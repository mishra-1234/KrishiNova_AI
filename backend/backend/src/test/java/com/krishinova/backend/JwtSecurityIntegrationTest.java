package com.krishinova.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.repository.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class JwtSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String registerAndLoginFarmer(String email, String phone) throws Exception {
        String registerPayload = String.format("""
                {
                  "fullName": "Security Test Farmer",
                  "email": "%s",
                  "phone": "%s",
                  "password": "plainPassword123",
                  "state": "Odisha",
                  "district": "Ganjam",
                  "village": "Brahmapur"
                }
                """, email, phone);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated());

        return loginAndExtractToken(email, "plainPassword123");
    }

    private String loginAndExtractToken(String email, String password) throws Exception {
        String loginPayload = String.format("""
                {
                  "email": "%s",
                  "password": "%s"
                }
                """, email, password);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data")
                .get("accessToken")
                .asText();
    }

    private String seedAndLoginAdmin(String email, String phone) throws Exception {
        User admin = new User();
        admin.setFullName("System Admin");
        admin.setEmail(email);
        admin.setPhone(phone);
        admin.setPassword("adminPass123");
        admin.setState("Odisha");
        admin.setDistrict("Khordha");
        admin.setVillage("Bhubaneswar");
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        userRepository.save(admin);

        return loginAndExtractToken(email, "adminPass123");
    }

    @Test
    void actuatorHealthAndProbes_allowUnauthenticatedGetOnly_whileApisRemainProtected() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").exists());

        mockMvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").exists());

        mockMvc.perform(post("/actuator/health"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void missingJwtAndLegacyEmailHeaderOnly_return401() throws Exception {
        mockMvc.perform(get("/api/auth/profile")
                        .header("X-User-Email", "farmer@example.com"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/farmer/profile")
                        .header("X-User-Email", "farmer@example.com"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/farms")
                        .header("X-User-Email", "farmer@example.com"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/admin/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void invalidAndExpiredJwt_return401() throws Exception {
        String email = "jwt.expired@example.com";
        registerAndLoginFarmer(email, "9345678901");
        User user = userRepository.findByEmail(email).orElseThrow();

        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        String expiredToken = Jwts.builder()
                .subject(email)
                .claim("userId", user.getId())
                .claim("email", email)
                .claim("role", Role.FARMER.name())
                .issuedAt(Date.from(Instant.now().minusSeconds(7200)))
                .expiration(Date.from(Instant.now().minusSeconds(3600)))
                .signWith(key)
                .compact();

        mockMvc.perform(get("/api/farmer/profile")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/farms")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void farmerCannotAccessAdminDashboard_andEmailHeaderIsIgnored() throws Exception {
        String tokenA = registerAndLoginFarmer("jwt.farmer.a@example.com", "9345678902");
        registerAndLoginFarmer("jwt.farmer.b@example.com", "9345678903");

        // FARMER role receives 403 Forbidden on ADMIN-only dashboard
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));

        // Even if X-User-Email tries to spoof Farmer B, SecurityContext uses Farmer A from JWT
        mockMvc.perform(get("/api/farmer/profile")
                        .header("Authorization", "Bearer " + tokenA)
                        .header("X-User-Email", "jwt.farmer.b@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.farmer.email").value("jwt.farmer.a@example.com"));

        // GET /api/auth/profile works with Bearer token
        mockMvc.perform(get("/api/auth/profile")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("jwt.farmer.a@example.com"))
                .andExpect(jsonPath("$.user.password").doesNotExist());
    }

    @Test
    void adminCanAccessDashboard_cannotAccessFarmerProfile_andUnknownRouteReturns404() throws Exception {
        registerAndLoginFarmer("jwt.farmer.count@example.com", "9345678904");
        String adminToken = seedAndLoginAdmin("jwt.admin@krishinova.com", "9345678905");

        // ADMIN accessing GET /api/admin/dashboard receives 200 OK with dashboard stats
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalUsers").isNumber())
                .andExpect(jsonPath("$.data.totalFarmers").isNumber())
                .andExpect(jsonPath("$.data.totalAdmins").isNumber())
                .andExpect(jsonPath("$.data.totalFarms").isNumber())
                .andExpect(jsonPath("$.data.activeUsers").isNumber());

        // ADMIN accessing FARMER-only GET /api/farmer/profile receives 403 Forbidden
        mockMvc.perform(get("/api/farmer/profile")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));

        // Unmatched ADMIN route returns 404 Not Found (not 500)
        mockMvc.perform(get("/api/admin/nonexistent")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void adminUsersEndpoint_enforcesRolesAndExcludesPasswords() throws Exception {
        String farmerToken = registerAndLoginFarmer("jwt.users.farmer@example.com", "9345678906");
        String adminToken = seedAndLoginAdmin("jwt.users.admin@krishinova.com", "9345678907");

        // ADMIN -> 200 OK without exposing passwords
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data[0].password").doesNotExist())
                .andExpect(content().string(not(containsString("adminPass123"))))
                .andExpect(content().string(not(containsString("plainPassword123"))));

        // FARMER -> 403 Forbidden
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));

        // Missing token -> 401 Unauthorized
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        // Invalid token -> 401 Unauthorized
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void publicRegistrationWithAdminRolePayload_assignsFarmerAndDeniesAdminEndpoints() throws Exception {
        String payload = """
                {
                  "fullName": "Attempted Escalation",
                  "email": "escalate.attempt@example.com",
                  "phone": "9345678999",
                  "password": "password123",
                  "state": "Odisha",
                  "district": "Ganjam",
                  "village": "Brahmapur",
                  "role": "ADMIN"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("FARMER"));

        String token = loginAndExtractToken("escalate.attempt@example.com", "password123");

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
