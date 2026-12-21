package com.krishinova.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishinova.backend.entity.PasswordResetOtp;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.repository.PasswordResetOtpRepository;
import com.krishinova.backend.repository.UserRepository;
import com.krishinova.backend.security.PasswordMigrationHelper;
import com.krishinova.backend.service.ForgotPasswordRateLimiter;
import com.krishinova.backend.service.OtpEmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ForgotPasswordIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordResetOtpRepository otpRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ForgotPasswordRateLimiter rateLimiter;

    @MockitoBean
    private OtpEmailService otpEmailService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        rateLimiter.clearAll();
        clearInvocations(otpEmailService);
    }

    private void registerFarmer(String email, String phone, String password) throws Exception {
        String payload = """
                {
                  "fullName": "OTP Test Farmer",
                  "email": "%s",
                  "phone": "%s",
                  "password": "%s",
                  "state": "Odisha",
                  "district": "Ganjam",
                  "village": "Brahmapur"
                }
                """.formatted(email, phone, password);
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());
    }

    private String captureDispatchedOtp(String email) {
        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(otpEmailService, atLeastOnce())
                .sendPasswordResetOtp(org.mockito.ArgumentMatchers.eq(email), anyString(), otpCaptor.capture());
        return otpCaptor.getValue();
    }

    @Test
    void fullForgotPasswordFlow_verifyResetLoginAndRejectTokenReuse() throws Exception {
        String email = "otp.flow.farmer@example.com";
        registerFarmer(email, "9822222201", "oldPass123");

        String sendBody = """
                {
                  "email": "%s"
                }
                """.formatted(email);

        MvcResult sendResult = mockMvc.perform(post("/api/auth/forgot-password/send-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sendBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.expiresInSeconds").value(300))
                .andExpect(jsonPath("$.data.resendCooldownSeconds").value(60))
                .andReturn();

        String otp = captureDispatchedOtp(email);
        assertEquals(6, otp.length());
        assertFalse(sendResult.getResponse().getContentAsString().contains(otp));

        // Stored OTP must be hashed, never plain text
        PasswordResetOtp stored = otpRepository.findTopByEmailOrderByCreatedAtDescIdDesc(email).orElseThrow();
        assertNotEquals(otp, stored.getOtpHash());
        assertEquals(64, stored.getOtpHash().length());

        // Email alone cannot reset password without resetToken
        String emailOnlyReset = """
                {
                  "email": "%s",
                  "resetToken": "",
                  "newPassword": "newPass456"
                }
                """.formatted(email);
        mockMvc.perform(post("/api/auth/forgot-password/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(emailOnlyReset))
                .andExpect(status().isBadRequest());

        // Verify valid OTP
        String verifyBody = """
                {
                  "email": "%s",
                  "otp": "%s"
                }
                """.formatted(email, otp);

        MvcResult verifyResult = mockMvc.perform(post("/api/auth/forgot-password/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(verifyBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.resetToken").isNotEmpty())
                .andReturn();

        JsonNode verifyJson = objectMapper.readTree(verifyResult.getResponse().getContentAsString());
        String resetToken = verifyJson.get("data").get("resetToken").asText();

        // OTP reuse is blocked after verification
        mockMvc.perform(post("/api/auth/forgot-password/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(verifyBody))
                .andExpect(status().isBadRequest());

        // Reset password cleanly
        String resetBody = """
                {
                  "email": "%s",
                  "resetToken": "%s",
                  "newPassword": "newPass456"
                }
                """.formatted(email, resetToken);

        mockMvc.perform(post("/api/auth/forgot-password/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resetBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        User updatedUser = userRepository.findByEmail(email).orElseThrow();
        assertNotEquals("newPass456", updatedUser.getPassword());
        assertTrue(PasswordMigrationHelper.isBcryptHash(updatedUser.getPassword()));

        // Reset token cannot be reused
        mockMvc.perform(post("/api/auth/forgot-password/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resetBody))
                .andExpect(status().isBadRequest());

        // Login succeeds with new password and fails with old password
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "oldPass123"
                                }
                                """.formatted(email)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "newPass456"
                                }
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty());
    }

    @Test
    void wrongOtpAndFiveAttemptLimit_locksOtp() throws Exception {
        String email = "otp.attempts@example.com";
        registerFarmer(email, "9822222202", "pass1234");

        mockMvc.perform(post("/api/auth/forgot-password/send-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s" }
                                """.formatted(email)))
                .andExpect(status().isOk());

        String validOtp = captureDispatchedOtp(email);
        String wrongOtp = validOtp.equals("000000") ? "111111" : "000000";

        String wrongBody = """
                {
                  "email": "%s",
                  "otp": "%s"
                }
                """.formatted(email, wrongOtp);

        for (int attempt = 1; attempt <= 4; attempt++) {
            mockMvc.perform(post("/api/auth/forgot-password/verify-otp")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(wrongBody))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message", containsString("remaining")));
        }

        // 5th incorrect attempt locks OTP
        mockMvc.perform(post("/api/auth/forgot-password/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wrongBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Maximum incorrect OTP attempts")));

        // Valid OTP must now fail because OTP is invalidated after 5 wrong attempts
        mockMvc.perform(post("/api/auth/forgot-password/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "otp": "%s"
                                }
                                """.formatted(email, validOtp)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void expiredOtp_isRejectedCleanly() throws Exception {
        String email = "otp.expired@example.com";
        registerFarmer(email, "9822222203", "pass1234");

        mockMvc.perform(post("/api/auth/forgot-password/send-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s" }
                                """.formatted(email)))
                .andExpect(status().isOk());

        String validOtp = captureDispatchedOtp(email);

        PasswordResetOtp stored = otpRepository.findTopByEmailOrderByCreatedAtDescIdDesc(email).orElseThrow();
        stored.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        otpRepository.saveAndFlush(stored);

        mockMvc.perform(post("/api/auth/forgot-password/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "otp": "%s"
                                }
                                """.formatted(email, validOtp)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("expired")));
    }

    @Test
    void resendCooldownAndInvalidationOfPreviousOtp_areEnforced() throws Exception {
        String email = "otp.resend@example.com";
        registerFarmer(email, "9822222204", "pass1234");

        mockMvc.perform(post("/api/auth/forgot-password/send-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s" }
                                """.formatted(email)))
                .andExpect(status().isOk());

        String firstOtp = captureDispatchedOtp(email);

        // Immediate resend within 60s returns 429 Too Many Requests
        mockMvc.perform(post("/api/auth/forgot-password/send-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s" }
                                """.formatted(email)))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.message", containsString("wait")));

        // Advance past cooldown and resend -> invalidates first OTP
        rateLimiter.clearCooldownForEmail(email);
        clearInvocations(otpEmailService);

        mockMvc.perform(post("/api/auth/forgot-password/send-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s" }
                                """.formatted(email)))
                .andExpect(status().isOk());

        String secondOtp = captureDispatchedOtp(email);

        // If the random generator ever collided, ensure test verifies DB invalidation state cleanly
        if (!firstOtp.equals(secondOtp)) {
            mockMvc.perform(post("/api/auth/forgot-password/verify-otp")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "email": "%s",
                                      "otp": "%s"
                                    }
                                    """.formatted(email, firstOtp)))
                    .andExpect(status().isBadRequest());
        }

        // Second OTP succeeds
        mockMvc.perform(post("/api/auth/forgot-password/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "otp": "%s"
                                }
                                """.formatted(email, secondOtp)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.resetToken").isNotEmpty());
    }

    @Test
    void unknownEmail_returnsGeneric200AndDoesNotSendEmail() throws Exception {
        String email = "nonexistent.farmer@example.com";

        mockMvc.perform(post("/api/auth/forgot-password/send-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "%s" }
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message", containsString("If an account exists")))
                .andExpect(content().string(not(containsString("not found"))));

        verify(otpEmailService, never()).sendPasswordResetOtp(anyString(), anyString(), anyString());
        assertTrue(otpRepository.findTopByEmailOrderByCreatedAtDescIdDesc(email).isEmpty());
    }

    @Test
    void spoofedXForwardedForHeader_doesNotBypassIpRateLimit() throws Exception {
        for (int i = 1; i <= 20; i++) {
            mockMvc.perform(post("/api/auth/forgot-password/send-otp")
                            .header("X-Forwarded-For", "203.0.113." + i)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "email": "ip.limit.%d@example.com" }
                                    """.formatted(i)))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(post("/api/auth/forgot-password/send-otp")
                        .header("X-Forwarded-For", "203.0.113.99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "email": "ip.limit.21@example.com" }
                                """))
                .andExpect(status().isTooManyRequests());
    }
}
