package com.krishinova.backend.service;

import com.krishinova.backend.exception.RateLimitException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory sliding-window rate limiter and resend cooldown guard for forgot-password endpoints.
 */
@Component
public class ForgotPasswordRateLimiter {

    public static final int RESEND_COOLDOWN_SECONDS = 60;
    private static final long WINDOW_SECONDS = 15 * 60L;
    private static final int MAX_SEND_PER_EMAIL = 5;
    private static final int MAX_SEND_PER_IP = 20;
    private static final int MAX_VERIFY_PER_EMAIL = 15;
    private static final int MAX_VERIFY_PER_IP = 40;
    private static final int MAX_RESET_PER_EMAIL = 10;
    private static final int MAX_RESET_PER_IP = 30;

    private final Map<String, Deque<Instant>> requestWindows = new ConcurrentHashMap<>();
    private final Map<String, Instant> lastSendByEmail = new ConcurrentHashMap<>();

    public void checkAndRecordSendOtp(String normalizedEmail, String clientIp) {
        Instant now = Instant.now();

        Instant lastSent = lastSendByEmail.get(normalizedEmail);
        if (lastSent != null) {
            long elapsed = now.getEpochSecond() - lastSent.getEpochSecond();
            if (elapsed < RESEND_COOLDOWN_SECONDS) {
                long remaining = RESEND_COOLDOWN_SECONDS - elapsed;
                throw new RateLimitException(
                        "Please wait " + remaining + " second(s) before requesting another OTP.");
            }
        }

        enforceWindow("send:email:" + normalizedEmail, MAX_SEND_PER_EMAIL, now,
                "Too many OTP requests for this email. Please try again later.");
        enforceWindow("send:ip:" + safeIp(clientIp), MAX_SEND_PER_IP, now,
                "Too many OTP requests from this network. Please try again later.");

        lastSendByEmail.put(normalizedEmail, now);
    }

    public void checkAndRecordVerifyOtp(String normalizedEmail, String clientIp) {
        Instant now = Instant.now();
        enforceWindow("verify:email:" + normalizedEmail, MAX_VERIFY_PER_EMAIL, now,
                "Too many verification attempts. Please try again later.");
        enforceWindow("verify:ip:" + safeIp(clientIp), MAX_VERIFY_PER_IP, now,
                "Too many verification attempts from this network. Please try again later.");
    }

    public void checkAndRecordResetPassword(String normalizedEmail, String clientIp) {
        Instant now = Instant.now();
        enforceWindow("reset:email:" + normalizedEmail, MAX_RESET_PER_EMAIL, now,
                "Too many password reset attempts. Please try again later.");
        enforceWindow("reset:ip:" + safeIp(clientIp), MAX_RESET_PER_IP, now,
                "Too many password reset attempts from this network. Please try again later.");
    }

    public void clearCooldownForEmail(String normalizedEmail) {
        lastSendByEmail.remove(normalizedEmail);
    }

    public void clearAll() {
        requestWindows.clear();
        lastSendByEmail.clear();
    }

    private void enforceWindow(String key, int limit, Instant now, String message) {
        Deque<Instant> timestamps = requestWindows.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            Instant cutoff = now.minusSeconds(WINDOW_SECONDS);
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= limit) {
                throw new RateLimitException(message);
            }
            timestamps.addLast(now);
        }
    }

    private String safeIp(String clientIp) {
        return (clientIp == null || clientIp.isBlank()) ? "unknown" : clientIp.trim();
    }
}
