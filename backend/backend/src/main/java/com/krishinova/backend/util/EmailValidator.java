package com.krishinova.backend.util;

import com.krishinova.backend.exception.BadRequestException;

import java.util.Locale;
import java.util.regex.Pattern;

public final class EmailValidator {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private EmailValidator() {
    }

    public static String normalizeAndValidate(String email) {
        if (email == null || email.isBlank()) {
            throw new BadRequestException("Valid user email is required");
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new BadRequestException("User email must be a valid email address");
        }
        return normalized;
    }
}
