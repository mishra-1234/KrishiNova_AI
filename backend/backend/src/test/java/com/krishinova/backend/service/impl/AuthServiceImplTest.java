package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.LoginRequest;
import com.krishinova.backend.dto.request.RegisterRequest;
import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.AuthResponse;
import com.krishinova.backend.dto.response.LoginData;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.exception.AccountInactiveException;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.exception.DuplicateResourceException;
import com.krishinova.backend.exception.InvalidCredentialsException;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.UserRepository;
import com.krishinova.backend.security.JwtService;
import com.krishinova.backend.security.PasswordMigrationHelper;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    private JwtService jwtService;
    private PasswordEncoder passwordEncoder;
    private AuthServiceImpl authService;

    private RegisterRequest registerRequest;
    private User savedFarmer;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService("TestJwtSecretKeyForUnitTestingAtLeast32BytesLong!", 86400);
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthServiceImpl(userRepository, jwtService, null, passwordEncoder);

        registerRequest = new RegisterRequest();
        registerRequest.setFullName("Dibyajeet Mishra");
        registerRequest.setEmail("Farmer@Example.com");
        registerRequest.setPhone("9876543210");
        registerRequest.setPassword("123456");
        registerRequest.setState("Odisha");
        registerRequest.setDistrict("Ganjam");
        registerRequest.setVillage("Brahmapur");

        savedFarmer = new User();
        savedFarmer.setId(1L);
        savedFarmer.setFullName("Dibyajeet Mishra");
        savedFarmer.setEmail("farmer@example.com");
        savedFarmer.setPhone("9876543210");
        savedFarmer.setPassword(passwordEncoder.encode("123456"));
        savedFarmer.setState("Odisha");
        savedFarmer.setDistrict("Ganjam");
        savedFarmer.setVillage("Brahmapur");
        savedFarmer.setRole(Role.FARMER);
        savedFarmer.setActive(true);
        savedFarmer.setCreatedAt(LocalDateTime.now());
    }

    @Test
    void registerFarmer_assignsFarmerRoleAndHashesPasswordWithBcrypt() {
        when(userRepository.existsByEmail("farmer@example.com")).thenReturn(false);
        when(userRepository.existsByPhone("9876543210")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenReturn(savedFarmer);

        AuthResponse response = authService.registerFarmer(registerRequest);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals(Role.FARMER, userCaptor.getValue().getRole());
        assertEquals("farmer@example.com", userCaptor.getValue().getEmail());
        String encoded = userCaptor.getValue().getPassword();
        assertNotEquals("123456", encoded);
        assertTrue(PasswordMigrationHelper.isBcryptHash(encoded));
        assertTrue(passwordEncoder.matches("123456", encoded));
        assertTrue(Boolean.TRUE.equals(userCaptor.getValue().getActive()));

        assertTrue(response.isSuccess());
        assertEquals("Registration successful", response.getMessage());
        assertNotNull(response.getUser());
        assertEquals(Role.FARMER, response.getUser().getRole());
        assertEquals("farmer@example.com", response.getUser().getEmail());
    }

    @Test
    void registerFarmer_throwsDuplicateResourceException_whenEmailExists() {
        when(userRepository.existsByEmail("farmer@example.com")).thenReturn(true);

        DuplicateResourceException ex = assertThrows(
                DuplicateResourceException.class,
                () -> authService.registerFarmer(registerRequest)
        );
        assertEquals("Email already registered", ex.getMessage());
    }

    @Test
    void registerFarmer_throwsDuplicateResourceException_whenPhoneExists() {
        when(userRepository.existsByEmail("farmer@example.com")).thenReturn(false);
        when(userRepository.existsByPhone("9876543210")).thenReturn(true);

        DuplicateResourceException ex = assertThrows(
                DuplicateResourceException.class,
                () -> authService.registerFarmer(registerRequest)
        );
        assertEquals("Phone number already registered", ex.getMessage());
    }

    @Test
    void loginFarmer_succeedsWithValidCredentialsAndReturnsSignedJwt() {
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail("farmer@example.com");
        loginRequest.setPassword("123456");

        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(savedFarmer));

        ApiResponse<LoginData> response = authService.loginFarmer(loginRequest);

        assertTrue(response.isSuccess());
        assertEquals("Login successful", response.getMessage());
        assertNotNull(response.getData());
        assertEquals("Bearer", response.getData().getTokenType());
        assertEquals(86400, response.getData().getExpiresIn());
        assertEquals(1L, response.getData().getUser().getId());
        assertEquals(Role.FARMER, response.getData().getUser().getRole());

        Claims claims = jwtService.parseAndValidateClaims(response.getData().getAccessToken());
        assertEquals("farmer@example.com", jwtService.extractEmail(claims));
        assertEquals(1L, jwtService.extractUserId(claims));
        assertEquals(Role.FARMER, jwtService.extractRole(claims));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void loginFarmer_upgradesLegacyPlainTextPasswordToBcryptWithoutInvalidatingAccount() {
        User legacyFarmer = new User();
        legacyFarmer.setId(2L);
        legacyFarmer.setFullName("Legacy Farmer");
        legacyFarmer.setEmail("legacy@example.com");
        legacyFarmer.setPhone("9876543219");
        legacyFarmer.setPassword("legacyPass123");
        legacyFarmer.setState("Odisha");
        legacyFarmer.setDistrict("Khordha");
        legacyFarmer.setVillage("Jatni");
        legacyFarmer.setRole(Role.FARMER);
        legacyFarmer.setActive(true);

        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail("legacy@example.com");
        loginRequest.setPassword("legacyPass123");

        when(userRepository.findByEmail("legacy@example.com")).thenReturn(Optional.of(legacyFarmer));

        ApiResponse<LoginData> response = authService.loginFarmer(loginRequest);

        assertTrue(response.isSuccess());
        assertNotNull(response.getData());
        verify(userRepository).save(legacyFarmer);
        assertNotEquals("legacyPass123", legacyFarmer.getPassword());
        assertTrue(PasswordMigrationHelper.isBcryptHash(legacyFarmer.getPassword()));
        assertTrue(passwordEncoder.matches("legacyPass123", legacyFarmer.getPassword()));
    }

    @Test
    void loginFarmer_throwsInvalidCredentials_whenPasswordWrong() {
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail("farmer@example.com");
        loginRequest.setPassword("wrongpass");

        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(savedFarmer));

        assertThrows(InvalidCredentialsException.class, () -> authService.loginFarmer(loginRequest));
    }

    @Test
    void loginFarmer_throwsInvalidCredentials_whenEmailUnregistered() {
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail("unknown@example.com");
        loginRequest.setPassword("123456");

        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class, () -> authService.loginFarmer(loginRequest));
    }

    @Test
    void loginFarmer_throwsAccountInactive_whenUserInactive() {
        savedFarmer.setActive(false);
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail("farmer@example.com");
        loginRequest.setPassword("123456");

        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(savedFarmer));

        assertThrows(AccountInactiveException.class, () -> authService.loginFarmer(loginRequest));
    }

    @Test
    void getProfileByEmail_returnsProfile() {
        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(savedFarmer));

        AuthResponse response = authService.getProfileByEmail("Farmer@Example.com");

        assertTrue(response.isSuccess());
        assertEquals("Profile fetched successfully", response.getMessage());
        assertEquals("farmer@example.com", response.getUser().getEmail());
    }

    @Test
    void getProfileByEmail_throwsBadRequest_whenEmailMissingOrInvalid() {
        assertThrows(BadRequestException.class, () -> authService.getProfileByEmail(null));
        assertThrows(BadRequestException.class, () -> authService.getProfileByEmail("not-an-email"));
    }

    @Test
    void getProfileByEmail_throwsResourceNotFound_whenUserMissing() {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> authService.getProfileByEmail("missing@example.com"));
    }
}
