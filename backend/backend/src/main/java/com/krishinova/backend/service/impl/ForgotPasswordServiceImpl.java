package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.ForgotPasswordResetRequest;
import com.krishinova.backend.dto.request.ForgotPasswordSendOtpRequest;
import com.krishinova.backend.dto.request.ForgotPasswordVerifyOtpRequest;
import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.OtpSendResponse;
import com.krishinova.backend.dto.response.OtpVerifyResponse;
import com.krishinova.backend.entity.PasswordResetOtp;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.repository.PasswordResetOtpRepository;
import com.krishinova.backend.repository.UserRepository;
import com.krishinova.backend.service.ForgotPasswordRateLimiter;
import com.krishinova.backend.service.ForgotPasswordService;
import com.krishinova.backend.service.OtpEmailService;
import com.krishinova.backend.util.EmailValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

@Service
public class ForgotPasswordServiceImpl implements ForgotPasswordService {

    private static final Logger log = LoggerFactory.getLogger(ForgotPasswordServiceImpl.class);

    public static final int OTP_EXPIRY_MINUTES = 5;
    public static final int MAX_VERIFICATION_ATTEMPTS = 5;
    public static final int RESET_TOKEN_EXPIRY_MINUTES = 10;
    private static final String GENERIC_SEND_MESSAGE =
            "If an account exists for this email, a verification OTP has been sent.";

    private final UserRepository userRepository;
    private final PasswordResetOtpRepository otpRepository;
    private final OtpEmailService otpEmailService;
    private final ForgotPasswordRateLimiter rateLimiter;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();
    private final Clock clock;

    @Autowired
    public ForgotPasswordServiceImpl(
            UserRepository userRepository,
            PasswordResetOtpRepository otpRepository,
            OtpEmailService otpEmailService,
            ForgotPasswordRateLimiter rateLimiter,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.otpRepository = otpRepository;
        this.otpEmailService = otpEmailService;
        this.rateLimiter = rateLimiter;
        this.passwordEncoder = passwordEncoder != null ? passwordEncoder : new BCryptPasswordEncoder();
        this.clock = Clock.systemDefaultZone();
    }

    public ForgotPasswordServiceImpl(
            UserRepository userRepository,
            PasswordResetOtpRepository otpRepository,
            OtpEmailService otpEmailService,
            ForgotPasswordRateLimiter rateLimiter) {
        this(userRepository, otpRepository, otpEmailService, rateLimiter, new BCryptPasswordEncoder());
    }

    @Override
    @Transactional
    public ApiResponse<OtpSendResponse> sendOtp(ForgotPasswordSendOtpRequest request, String clientIp) {
        String normalizedEmail = EmailValidator.normalizeAndValidate(request.getEmail());
        rateLimiter.checkAndRecordSendOtp(normalizedEmail, clientIp);

        Optional<User> userOpt = userRepository.findByEmail(normalizedEmail);
        if (userOpt.isPresent() && Boolean.TRUE.equals(userOpt.get().getActive())) {
            User user = userOpt.get();
            LocalDateTime now = LocalDateTime.now(clock);

            otpRepository.invalidateActiveOtpsByEmail(normalizedEmail);

            String rawOtp = String.format(Locale.ROOT, "%06d", secureRandom.nextInt(1_000_000));
            PasswordResetOtp record = new PasswordResetOtp();
            record.setUser(user);
            record.setEmail(normalizedEmail);
            record.setOtpHash(sha256Hex("otp:" + normalizedEmail + ":" + rawOtp));
            record.setExpiresAt(now.plusMinutes(OTP_EXPIRY_MINUTES));
            record.setAttemptCount(0);
            record.setVerified(false);
            record.setUsed(false);
            record.setInvalidated(false);
            record.setCreatedAt(now);

            otpRepository.saveAndFlush(record);
            try {
                otpEmailService.sendPasswordResetOtp(normalizedEmail, user.getFullName(), rawOtp);
            } catch (RuntimeException ex) {
                rateLimiter.clearCooldownForEmail(normalizedEmail);
                throw ex;
            }
            log.info("Password reset OTP generated for userId={}", user.getId());
        } else {
            // Return identical generic response for unknown or inactive accounts to prevent enumeration.
            log.info("Password reset OTP request handled with generic response");
        }

        return ApiResponse.success(
                GENERIC_SEND_MESSAGE,
                new OtpSendResponse(
                        OTP_EXPIRY_MINUTES * 60,
                        ForgotPasswordRateLimiter.RESEND_COOLDOWN_SECONDS
                )
        );
    }

    @Override
    @Transactional(noRollbackFor = BadRequestException.class)
    public ApiResponse<OtpVerifyResponse> verifyOtp(ForgotPasswordVerifyOtpRequest request, String clientIp) {
        String normalizedEmail = EmailValidator.normalizeAndValidate(request.getEmail());
        rateLimiter.checkAndRecordVerifyOtp(normalizedEmail, clientIp);

        User user = userRepository.findByEmail(normalizedEmail).orElse(null);
        if (user == null || !Boolean.TRUE.equals(user.getActive())) {
            throw new BadRequestException("Invalid or expired OTP.");
        }

        PasswordResetOtp record = otpRepository.findTopByEmailOrderByCreatedAtDescIdDesc(normalizedEmail)
                .orElseThrow(() -> new BadRequestException("Invalid or expired OTP."));

        if (Boolean.TRUE.equals(record.getUsed())
                || Boolean.TRUE.equals(record.getInvalidated())
                || Boolean.TRUE.equals(record.getVerified())) {
            throw new BadRequestException("This OTP is no longer active. Please request a new OTP.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        if (now.isAfter(record.getExpiresAt())) {
            record.setInvalidated(true);
            otpRepository.saveAndFlush(record);
            throw new BadRequestException("OTP has expired. Please request a new OTP.");
        }

        int currentAttempts = record.getAttemptCount() == null ? 0 : record.getAttemptCount();
        if (currentAttempts >= MAX_VERIFICATION_ATTEMPTS) {
            record.setInvalidated(true);
            otpRepository.saveAndFlush(record);
            throw new BadRequestException("Maximum incorrect OTP attempts exceeded. Please request a new OTP.");
        }

        String submittedHash = sha256Hex("otp:" + normalizedEmail + ":" + request.getOtp().trim());
        if (!constantTimeEquals(record.getOtpHash(), submittedHash)) {
            int nextAttempts = currentAttempts + 1;
            record.setAttemptCount(nextAttempts);
            if (nextAttempts >= MAX_VERIFICATION_ATTEMPTS) {
                record.setInvalidated(true);
                otpRepository.saveAndFlush(record);
                throw new BadRequestException("Maximum incorrect OTP attempts exceeded. Please request a new OTP.");
            }
            otpRepository.saveAndFlush(record);
            int remaining = MAX_VERIFICATION_ATTEMPTS - nextAttempts;
            throw new BadRequestException("Invalid OTP. " + remaining + " attempt(s) remaining.");
        }

        String rawResetToken = generateResetToken();
        record.setVerified(true);
        record.setResetTokenHash(sha256Hex("reset:" + normalizedEmail + ":" + rawResetToken));
        record.setResetTokenExpiresAt(now.plusMinutes(RESET_TOKEN_EXPIRY_MINUTES));
        otpRepository.saveAndFlush(record);

        log.info("Password reset OTP verified for userId={}", user.getId());
        return ApiResponse.success(
                "OTP verified successfully.",
                new OtpVerifyResponse(rawResetToken, RESET_TOKEN_EXPIRY_MINUTES * 60)
        );
    }

    @Override
    @Transactional(noRollbackFor = BadRequestException.class)
    public ApiResponse<Void> resetPassword(ForgotPasswordResetRequest request, String clientIp) {
        String normalizedEmail = EmailValidator.normalizeAndValidate(request.getEmail());
        rateLimiter.checkAndRecordResetPassword(normalizedEmail, clientIp);

        User user = userRepository.findByEmail(normalizedEmail).orElse(null);
        if (user == null || !Boolean.TRUE.equals(user.getActive())) {
            throw new BadRequestException("Invalid or expired password reset session.");
        }

        PasswordResetOtp record = otpRepository.findTopByEmailOrderByCreatedAtDescIdDesc(normalizedEmail)
                .orElseThrow(() -> new BadRequestException("Invalid or expired password reset session."));

        LocalDateTime now = LocalDateTime.now(clock);
        if (!Boolean.TRUE.equals(record.getVerified())
                || Boolean.TRUE.equals(record.getUsed())
                || Boolean.TRUE.equals(record.getInvalidated())
                || record.getResetTokenHash() == null
                || record.getResetTokenExpiresAt() == null
                || now.isAfter(record.getResetTokenExpiresAt())) {
            throw new BadRequestException("Reset token is invalid or has expired. Please restart verification.");
        }

        String submittedTokenHash = sha256Hex("reset:" + normalizedEmail + ":" + request.getResetToken().trim());
        if (!constantTimeEquals(record.getResetTokenHash(), submittedTokenHash)) {
            throw new BadRequestException("Invalid password reset token.");
        }

        record.setUsed(true);
        record.setInvalidated(true);
        otpRepository.saveAndFlush(record);

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.saveAndFlush(user);

        log.info("Password reset completed for userId={}", user.getId());
        return ApiResponse.success("Password reset successful. You can now log in with your new password.", null);
    }

    private String generateResetToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm not available", ex);
        }
    }

    private boolean constantTimeEquals(String expectedHex, String actualHex) {
        if (expectedHex == null || actualHex == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expectedHex.getBytes(StandardCharsets.UTF_8),
                actualHex.getBytes(StandardCharsets.UTF_8));
    }
}
