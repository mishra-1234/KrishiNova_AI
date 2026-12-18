package com.krishinova.backend.controller;

import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.AuthResponse;
import com.krishinova.backend.dto.response.LoginData;
import com.krishinova.backend.dto.response.UserResponse;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.exception.AccountInactiveException;
import com.krishinova.backend.exception.DuplicateResourceException;
import com.krishinova.backend.exception.InvalidCredentialsException;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.UserRepository;
import com.krishinova.backend.security.CustomAccessDeniedHandler;
import com.krishinova.backend.security.CustomAuthenticationEntryPoint;
import com.krishinova.backend.security.JwtAuthenticationFilter;
import com.krishinova.backend.security.JwtService;
import com.krishinova.backend.security.SecurityConfig;
import com.krishinova.backend.service.AuthService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        JwtService.class
})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AuthService authService;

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

    private User sampleFarmerEntity() {
        User user = new User();
        user.setId(1L);
        user.setFullName("Dibyajeet Mishra");
        user.setEmail("farmer@example.com");
        user.setPhone("9876543210");
        user.setPassword("secret123");
        user.setState("Odisha");
        user.setDistrict("Ganjam");
        user.setVillage("Brahmapur");
        user.setRole(Role.FARMER);
        user.setActive(true);
        return user;
    }

    @Test
    void registerFarmer_returns201AndExcludesPassword() throws Exception {
        when(authService.registerFarmer(any()))
                .thenReturn(new AuthResponse(true, "Registration successful", sampleFarmer()));

        String payload = """
                {
                  "fullName": "Dibyajeet Mishra",
                  "email": "farmer@example.com",
                  "phone": "9876543210",
                  "password": "secret123",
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
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Registration successful"))
                .andExpect(jsonPath("$.user.role").value("FARMER"))
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andExpect(content().string(not(containsString("secret123"))));
    }

    @Test
    void registerFarmer_returns400_whenValidationFails() throws Exception {
        String invalidPayload = """
                {
                  "fullName": "",
                  "email": "bad-email",
                  "phone": "12345",
                  "password": "123",
                  "state": "",
                  "district": "Ganjam",
                  "village": "Brahmapur"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.phone").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void registerFarmer_returns409_whenEmailDuplicate() throws Exception {
        when(authService.registerFarmer(any()))
                .thenThrow(new DuplicateResourceException("Email already registered"));

        String payload = """
                {
                  "fullName": "Dibyajeet Mishra",
                  "email": "farmer@example.com",
                  "phone": "9876543210",
                  "password": "secret123",
                  "state": "Odisha",
                  "district": "Ganjam",
                  "village": "Brahmapur"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Email already registered"));
    }

    @Test
    void loginFarmer_returns200WithJwtAndExcludesPassword() throws Exception {
        LoginData loginData = new LoginData("mock.jwt.token", "Bearer", 86400, sampleFarmer());
        when(authService.loginFarmer(any()))
                .thenReturn(ApiResponse.success("Login successful", loginData));

        String payload = """
                {
                  "email": "farmer@example.com",
                  "password": "secret123"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Login successful"))
                .andExpect(jsonPath("$.data.accessToken").value("mock.jwt.token"))
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.expiresIn").value(86400))
                .andExpect(jsonPath("$.data.user.email").value("farmer@example.com"))
                .andExpect(jsonPath("$.data.user.password").doesNotExist());
    }

    @Test
    void loginFarmer_returns401_whenCredentialsInvalid() throws Exception {
        when(authService.loginFarmer(any()))
                .thenThrow(new InvalidCredentialsException("Invalid email or password"));

        String payload = """
                {
                  "email": "farmer@example.com",
                  "password": "wrongpassword"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void loginFarmer_returns403_whenAccountInactive() throws Exception {
        when(authService.loginFarmer(any()))
                .thenThrow(new AccountInactiveException("Account is inactive. Please contact administrator."));

        String payload = """
                {
                  "email": "farmer@example.com",
                  "password": "secret123"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void getProfile_returns200_withValidBearerToken() throws Exception {
        User entity = sampleFarmerEntity();
        String token = jwtService.generateToken(entity);

        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(entity));
        when(authService.getProfileByEmail("farmer@example.com"))
                .thenReturn(new AuthResponse(true, "Profile fetched successfully", sampleFarmer()));

        mockMvc.perform(get("/api/auth/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.user.email").value("farmer@example.com"))
                .andExpect(jsonPath("$.user.password").doesNotExist());
    }

    @Test
    void getProfile_returns404_whenServiceThrowsNotFound() throws Exception {
        User entity = sampleFarmerEntity();
        String token = jwtService.generateToken(entity);

        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(entity));
        when(authService.getProfileByEmail("farmer@example.com"))
                .thenThrow(new ResourceNotFoundException("User not found"));

        mockMvc.perform(get("/api/auth/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("User not found"));
    }

    @Test
    void getProfile_returns401_whenBearerTokenMissing() throws Exception {
        mockMvc.perform(get("/api/auth/profile")
                        .header("X-User-Email", "farmer@example.com"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }
}
