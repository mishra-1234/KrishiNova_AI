package com.krishinova.backend.security;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.regex.Pattern;

/**
 * Supports BCrypt password hashing while transparently verifying and upgrading legacy
 * plain-text user passwords on login so existing accounts are preserved safely.
 */
public final class PasswordMigrationHelper {

    private static final Pattern BCRYPT_HASH_PATTERN =
            Pattern.compile("^\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}$");

    private PasswordMigrationHelper() {
    }

    public static boolean isBcryptHash(String storedPassword) {
        return storedPassword != null && BCRYPT_HASH_PATTERN.matcher(storedPassword).matches();
    }

    public static VerificationResult verify(
            String rawPassword,
            String storedPassword,
            PasswordEncoder passwordEncoder) {
        if (rawPassword == null || storedPassword == null || storedPassword.isBlank()) {
            return new VerificationResult(false, false);
        }
        if (isBcryptHash(storedPassword)) {
            return new VerificationResult(passwordEncoder.matches(rawPassword, storedPassword), false);
        }
        boolean legacyMatched = MessageDigest.isEqual(
                rawPassword.getBytes(StandardCharsets.UTF_8),
                storedPassword.getBytes(StandardCharsets.UTF_8)
        );
        return new VerificationResult(legacyMatched, legacyMatched);
    }

    public record VerificationResult(boolean matched, boolean needsHashUpgrade) {
    }
}
