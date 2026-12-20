package com.krishinova.backend.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Locale;
import java.util.Set;

/**
 * Binds official Data.gov.in / AGMARKNET Mandi API settings from application properties
 * and environment variables (MANDI_API_KEY, MANDI_RESOURCE_ID, MANDI_API_BASE_URL).
 */
@ConfigurationProperties(prefix = "app.mandi.gov")
public class GovernmentMandiProperties {

    public static final String DEFAULT_RESOURCE_ID = "9ef84268-d588-465a-a308-a864a43d0070";
    public static final String DEFAULT_BASE_URL = "https://api.data.gov.in/resource";

    private static final Logger log = LoggerFactory.getLogger(GovernmentMandiProperties.class);
    private static final Set<String> PLACEHOLDER_KEYS = Set.of(
            "your_data_gov_in_api_key",
            "your_api_key",
            "changeme",
            "replace_me"
    );

    private String apiKey = "";
    private String resourceId = DEFAULT_RESOURCE_ID;
    private String baseUrl = DEFAULT_BASE_URL;
    private long connectTimeoutMs = 5000L;
    private long readTimeoutMs = 15000L;

    @PostConstruct
    void logStartupDiagnostics() {
        if (isConfigured()) {
            log.info("Government Mandi API configured (resourceId={}, baseUrl={}, apiKey=configured)",
                    getTrimmedResourceId(), getTrimmedBaseUrl());
        } else {
            log.warn("Government Mandi API is NOT configured: {} (resourceId={}, baseUrl={}, apiKeyStatus={})",
                    getConfigurationIssueMessage(),
                    getTrimmedResourceId(),
                    getTrimmedBaseUrl(),
                    isPlaceholderApiKey() ? "placeholder" : (getTrimmedApiKey().isEmpty() ? "missing" : "present"));
        }
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey == null ? "" : apiKey;
    }

    public String getResourceId() {
        return resourceId;
    }

    public void setResourceId(String resourceId) {
        this.resourceId = resourceId == null ? "" : resourceId;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl == null ? "" : baseUrl;
    }

    public long getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public void setConnectTimeoutMs(long connectTimeoutMs) {
        this.connectTimeoutMs = connectTimeoutMs;
    }

    public long getReadTimeoutMs() {
        return readTimeoutMs;
    }

    public void setReadTimeoutMs(long readTimeoutMs) {
        this.readTimeoutMs = readTimeoutMs;
    }

    public String getTrimmedApiKey() {
        return apiKey == null ? "" : apiKey.trim();
    }

    public String getTrimmedResourceId() {
        String clean = resourceId == null ? "" : resourceId.trim();
        return clean.isEmpty() ? DEFAULT_RESOURCE_ID : clean;
    }

    public String getTrimmedBaseUrl() {
        String clean = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
        return clean;
    }

    public boolean isPlaceholderApiKey() {
        String clean = getTrimmedApiKey().toLowerCase(Locale.ROOT);
        if (clean.isEmpty()) {
            return false;
        }
        return PLACEHOLDER_KEYS.contains(clean)
                || clean.startsWith("replace_with_")
                || clean.startsWith("your_");
    }

    public boolean isApiKeyConfigured() {
        String clean = getTrimmedApiKey();
        return !clean.isEmpty() && !isPlaceholderApiKey();
    }

    public boolean isConfigured() {
        return isApiKeyConfigured()
                && !getTrimmedResourceId().isEmpty()
                && !getTrimmedBaseUrl().isEmpty();
    }

    public String getConfigurationIssueMessage() {
        if (getTrimmedApiKey().isEmpty()) {
            return "Government Mandi API key is not configured. Set MANDI_API_KEY in environment variables or IntelliJ Run Configuration.";
        }
        if (isPlaceholderApiKey()) {
            return "Government Mandi API key is still set to a placeholder value. Replace MANDI_API_KEY with your Data.gov.in API key.";
        }
        if (getTrimmedBaseUrl().isEmpty()) {
            return "Government Mandi API base URL is not configured. Set MANDI_API_BASE_URL.";
        }
        if (getTrimmedResourceId().isEmpty()) {
            return "Government Mandi API resource ID is not configured. Set MANDI_RESOURCE_ID.";
        }
        return null;
    }
}
