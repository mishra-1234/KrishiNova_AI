package com.krishinova.backend.config;

import org.springframework.util.StringUtils;

import java.util.Locale;

/**
 * Shared normalization and validation helpers for Google Gemini (GenAI) configuration.
 */
public final class GeminiConfigSupport {

    public static final String DEFAULT_MODEL = "gemini-2.5-flash";
    public static final String API_VERSION_V1 = "v1";
    public static final String API_VERSION_V1BETA = "v1beta";

    private GeminiConfigSupport() {
    }

    /**
     * Trims surrounding whitespace and matching quotes from credentials or config values.
     */
    public static String sanitizeValue(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.length() >= 2) {
            char first = trimmed.charAt(0);
            char last = trimmed.charAt(trimmed.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                trimmed = trimmed.substring(1, trimmed.length() - 1).trim();
            }
        }
        return trimmed;
    }

    /**
     * Normalizes GEMINI_MODEL values so blank, whitespace-padded, quoted, or leading-slash values
     * never produce malformed Google GenAI resource paths such as "models//..." or empty names.
     */
    public static String normalizeModelName(String rawModel) {
        String cleaned = sanitizeValue(rawModel);
        while (cleaned.startsWith("/")) {
            cleaned = cleaned.substring(1).trim();
        }
        return StringUtils.hasText(cleaned) ? cleaned : DEFAULT_MODEL;
    }

    /**
     * Resolves the primary Gemini API version ("v1beta" by default, matching google-genai SDK).
     */
    public static String resolvePrimaryApiVersion(String configuredVersion) {
        String cleaned = sanitizeValue(configuredVersion).toLowerCase(Locale.ROOT);
        if (API_VERSION_V1.equals(cleaned) || API_VERSION_V1BETA.equals(cleaned)) {
            return cleaned;
        }
        return API_VERSION_V1BETA;
    }

    /**
     * Returns whether an explicit Gemini API version override was configured.
     */
    public static boolean hasExplicitApiVersion(String configuredVersion) {
        String cleaned = sanitizeValue(configuredVersion).toLowerCase(Locale.ROOT);
        return API_VERSION_V1.equals(cleaned) || API_VERSION_V1BETA.equals(cleaned);
    }

    /**
     * Returns the alternate Gemini Developer API version to retry if HTTP 404 occurs in auto mode.
     */
    public static String alternateApiVersion(String primaryVersion) {
        return API_VERSION_V1.equalsIgnoreCase(primaryVersion) ? API_VERSION_V1BETA : API_VERSION_V1;
    }

    /**
     * Checks whether an API key is missing, blank, or an example placeholder value.
     */
    public static boolean isPlaceholderOrBlank(String value) {
        String cleaned = sanitizeValue(value);
        if (!StringUtils.hasText(cleaned)) {
            return true;
        }
        String normalized = cleaned.toLowerCase(Locale.ROOT);
        return normalized.startsWith("your_")
                || normalized.startsWith("replace_with_")
                || "changeme".equals(normalized);
    }
}
