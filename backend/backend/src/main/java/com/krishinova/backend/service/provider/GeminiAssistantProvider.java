package com.krishinova.backend.service.provider;

import com.google.genai.errors.ApiException;
import com.google.genai.errors.GenAiIOException;
import com.krishinova.backend.config.AssistantPromptConfig;
import com.krishinova.backend.config.GeminiClientConfig.GeminiFallbackSupport;
import com.krishinova.backend.config.GeminiConfigSupport;
import com.krishinova.backend.exception.RateLimitException;
import com.krishinova.backend.exception.ServiceUnavailableException;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Primary AssistantProvider backed by Spring AI ChatClient and Google Gemini (GenAI).
 */
@Component
@Primary
public class GeminiAssistantProvider implements AssistantProvider {

    public static final String PROVIDER_SOURCE = "GOOGLE_GEMINI";

    private static final Logger log = LoggerFactory.getLogger(GeminiAssistantProvider.class);
    private static final int MAX_REQUESTS_PER_WINDOW = 20;
    private static final Duration RATE_LIMIT_WINDOW = Duration.ofMinutes(1);
    private static final int MAX_LOG_DETAIL_CHARS = 300;
    private static final Pattern QUERY_KEY_PATTERN =
            Pattern.compile("(?i)([?&](?:api_?)?key=)[^&\\s\"']+");
    private static final Pattern URL_WITH_QUERY_PATTERN =
            Pattern.compile("https?://[^\\s\"']+\\?[^\\s\"']+");

    private final ChatClient chatClient;
    private final ChatClient fallbackChatClient;
    private final String apiKey;
    private final String modelName;
    private final String primaryApiVersion;
    private final String fallbackApiVersion;
    private final Map<Long, Deque<Instant>> requestTimestamps = new ConcurrentHashMap<>();

    @Autowired
    public GeminiAssistantProvider(
            ObjectProvider<ChatModel> chatModelProvider,
            ObjectProvider<GeminiFallbackSupport> fallbackSupportProvider,
            @Value("${spring.ai.google.genai.api-key:}") String apiKey,
            @Value("${spring.ai.google.genai.chat.model:gemini-2.5-flash}") String modelName) {
        this(
                buildClientBuilder(chatModelProvider.getIfAvailable()),
                apiKey,
                modelName,
                resolvePrimaryVersion(fallbackSupportProvider.getIfAvailable()),
                resolveFallbackVersion(fallbackSupportProvider.getIfAvailable()),
                resolveFallbackBuilder(fallbackSupportProvider.getIfAvailable())
        );
    }

    public GeminiAssistantProvider(ChatClient.Builder chatClientBuilder, String apiKey, String modelName) {
        this(chatClientBuilder, apiKey, modelName, GeminiConfigSupport.API_VERSION_V1BETA, null, null);
    }

    GeminiAssistantProvider(
            ChatClient.Builder chatClientBuilder,
            String apiKey,
            String modelName,
            String primaryApiVersion,
            String fallbackApiVersion,
            ChatClient.Builder fallbackChatClientBuilder) {
        this.apiKey = GeminiConfigSupport.sanitizeValue(apiKey);
        this.modelName = GeminiConfigSupport.normalizeModelName(modelName);
        this.primaryApiVersion = GeminiConfigSupport.resolvePrimaryApiVersion(primaryApiVersion);
        this.fallbackApiVersion = fallbackApiVersion;
        this.chatClient = buildDefaultSystemClient(chatClientBuilder);
        this.fallbackChatClient = buildDefaultSystemClient(fallbackChatClientBuilder);
    }

    private static ChatClient.Builder buildClientBuilder(ChatModel chatModel) {
        return chatModel != null ? ChatClient.builder(chatModel) : null;
    }

    private static ChatClient buildDefaultSystemClient(ChatClient.Builder builder) {
        return builder != null
                ? builder.defaultSystem(AssistantPromptConfig.FARMING_SYSTEM_PROMPT).build()
                : null;
    }

    private static String resolvePrimaryVersion(GeminiFallbackSupport support) {
        return support != null ? support.primaryApiVersion() : GeminiConfigSupport.API_VERSION_V1BETA;
    }

    private static String resolveFallbackVersion(GeminiFallbackSupport support) {
        return support != null ? support.fallbackApiVersion() : null;
    }

    private static ChatClient.Builder resolveFallbackBuilder(GeminiFallbackSupport support) {
        return support != null ? support.fallbackChatClientBuilder() : null;
    }

    @PostConstruct
    void logStartupDiagnostics() {
        if (isConfigured()) {
            log.info("KrishiNova AI Assistant (Google Gemini) configured (model={}, apiVersion={}, fallbackVersion={}, apiKey=configured)",
                    modelName, primaryApiVersion, fallbackApiVersion != null ? fallbackApiVersion : "none");
        } else {
            log.warn("KrishiNova AI Assistant (Google Gemini) is NOT configured (model={}, apiVersion={}, apiKey={})",
                    modelName, primaryApiVersion,
                    StringUtils.hasText(apiKey) ? "placeholder" : "missing");
        }
    }

    public boolean isConfigured() {
        return chatClient != null && !GeminiConfigSupport.isPlaceholderOrBlank(apiKey);
    }

    @Override
    public AssistantReply generateReply(Long userId, String message, String language) {
        if (!isConfigured()) {
            throw new ServiceUnavailableException(
                    "KrishiNova AI Assistant (Google Gemini) is not configured. Set GEMINI_API_KEY in environment variables or IntelliJ Run Configuration.");
        }

        enforceRateLimit(userId);
        String userPrompt = AssistantPromptConfig.buildUserPrompt(message, language);

        try {
            return invokeClient(chatClient, userPrompt);
        } catch (RuntimeException ex) {
            ApiException apiEx = findCause(ex, ApiException.class);
            if (apiEx != null && apiEx.code() == 404 && fallbackChatClient != null && fallbackApiVersion != null) {
                String safeDetail = sanitizeProviderMessage(apiEx.message());
                log.warn("Google Gemini HTTP 404 on apiVersion={} (model={}, detail={}); retrying with apiVersion={}",
                        primaryApiVersion, modelName, safeDetail.isEmpty() ? "<empty>" : safeDetail, fallbackApiVersion);
                return invokeWithMappedErrors(fallbackChatClient, userPrompt, fallbackApiVersion);
            }
            throw translateRuntimeFailure(ex, primaryApiVersion);
        }
    }

    private AssistantReply invokeWithMappedErrors(ChatClient client, String userPrompt, String apiVersion) {
        try {
            return invokeClient(client, userPrompt);
        } catch (RuntimeException ex) {
            throw translateRuntimeFailure(ex, apiVersion);
        }
    }

    private AssistantReply invokeClient(ChatClient client, String userPrompt) {
        String content = client.prompt()
                .user(userPrompt)
                .call()
                .content();

        if (content == null || content.isBlank()) {
            throw new ServiceUnavailableException(
                    "Google Gemini returned an empty response. Please try again.");
        }
        return new AssistantReply(content.trim(), PROVIDER_SOURCE);
    }

    private RuntimeException translateRuntimeFailure(RuntimeException ex, String apiVersion) {
        if (ex instanceof ServiceUnavailableException || ex instanceof RateLimitException) {
            return ex;
        }
        ApiException apiEx = findCause(ex, ApiException.class);
        if (apiEx != null) {
            return mapApiException(apiEx, apiVersion);
        }
        GenAiIOException ioEx = findCause(ex, GenAiIOException.class);
        if (ioEx != null) {
            return mapIoException(ioEx);
        }
        if (ex instanceof RestClientException) {
            log.warn("Google Gemini transport error: {}", ex.getClass().getSimpleName());
            if (isTimeoutCause(ex)) {
                return new ServiceUnavailableException(
                        "Google Gemini AI request timed out. Please try again shortly.");
            }
            return new ServiceUnavailableException(
                    "Unable to reach Google Gemini AI service. Please try again later.");
        }
        if (isTimeoutCause(ex)) {
            return new ServiceUnavailableException(
                    "Google Gemini AI request timed out. Please try again shortly.");
        }
        log.warn("Unexpected Google Gemini failure ({}): check service status and configuration",
                ex.getClass().getSimpleName());
        return new ServiceUnavailableException(
                "KrishiNova AI Assistant is temporarily unavailable. Please try again later.");
    }

    private RuntimeException mapApiException(ApiException ex, String apiVersion) {
        int code = ex.code();
        String status = ex.status() == null ? "" : ex.status().toUpperCase(Locale.ROOT);
        String safeDetail = sanitizeProviderMessage(ex.message());
        String msgLower = safeDetail.toLowerCase(Locale.ROOT);

        log.warn("Google Gemini API error (httpCode={}, status={}, model={}, apiVersion={}, detail={})",
                code, status, modelName, apiVersion, safeDetail.isEmpty() ? "<empty>" : safeDetail);

        if (code == 429 || "RESOURCE_EXHAUSTED".equals(status) || msgLower.contains("quota")) {
            return new RateLimitException(
                    "Google Gemini API quota or rate limit exceeded. Please wait a moment and try again.");
        }
        if (code == 401 || code == 403
                || "UNAUTHENTICATED".equals(status)
                || "PERMISSION_DENIED".equals(status)
                || (code == 400 && (msgLower.contains("api key") || msgLower.contains("api_key")))) {
            return new ServiceUnavailableException(
                    "Google Gemini API credentials are invalid or unauthorized. Please verify GEMINI_API_KEY.");
        }
        if (code == 404) {
            return new ServiceUnavailableException(
                    "Google Gemini returned HTTP 404 for model '" + modelName + "' on API " + apiVersion
                            + ". Verify GEMINI_MODEL is available for your GEMINI_API_KEY.");
        }
        if (code == 400) {
            return new ServiceUnavailableException(
                    "Google Gemini rejected the request for model '" + modelName + "' on API " + apiVersion
                            + ". Please verify GEMINI_MODEL and request settings.");
        }
        return new ServiceUnavailableException(
                "Google Gemini AI service is temporarily unavailable. Please try again later.");
    }

    private RuntimeException mapIoException(GenAiIOException ex) {
        log.warn("Google Gemini I/O error: {}", ex.getClass().getSimpleName());
        if (isTimeoutCause(ex)) {
            return new ServiceUnavailableException(
                    "Google Gemini AI request timed out. Please try again shortly.");
        }
        return new ServiceUnavailableException(
                "Unable to reach Google Gemini AI service. Check internet connectivity or try again later.");
    }

    /**
     * Strips any accidental API key values or query strings from upstream error text before logging.
     */
    String sanitizeProviderMessage(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String sanitized = raw.replace('\r', ' ').replace('\n', ' ').trim();
        if (StringUtils.hasText(apiKey)) {
            sanitized = sanitized.replace(apiKey, "[REDACTED]");
        }
        sanitized = QUERY_KEY_PATTERN.matcher(sanitized).replaceAll("$1[REDACTED]");
        sanitized = URL_WITH_QUERY_PATTERN.matcher(sanitized).replaceAll("[URL_REDACTED]");
        sanitized = sanitized.replaceAll("\\s{2,}", " ").trim();
        if (sanitized.length() > MAX_LOG_DETAIL_CHARS) {
            return sanitized.substring(0, MAX_LOG_DETAIL_CHARS) + "...";
        }
        return sanitized;
    }

    private void enforceRateLimit(Long userId) {
        if (userId == null) {
            return;
        }
        Instant now = Instant.now();
        Instant windowStart = now.minus(RATE_LIMIT_WINDOW);
        Deque<Instant> timestamps = requestTimestamps.computeIfAbsent(userId, ignored -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(windowStart)) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= MAX_REQUESTS_PER_WINDOW) {
                throw new RateLimitException(
                        "Too many assistant messages sent in a short time. Please wait a minute before trying again.");
            }
            timestamps.addLast(now);
        }
    }

    private <T extends Throwable> T findCause(Throwable ex, Class<T> targetType) {
        Throwable cursor = ex;
        while (cursor != null) {
            if (targetType.isInstance(cursor)) {
                return targetType.cast(cursor);
            }
            cursor = cursor.getCause();
        }
        return null;
    }

    private boolean isTimeoutCause(Throwable ex) {
        Throwable cursor = ex;
        while (cursor != null) {
            if (cursor instanceof SocketTimeoutException || cursor instanceof HttpTimeoutException) {
                return true;
            }
            String msg = cursor.getMessage();
            if (msg != null && msg.toLowerCase(Locale.ROOT).contains("timed out")) {
                return true;
            }
            cursor = cursor.getCause();
        }
        return false;
    }
}
