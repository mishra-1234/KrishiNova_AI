package com.krishinova.backend.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.genai.Client;
import com.google.genai.types.HttpOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.model.SpringAIModelProperties;
import org.springframework.ai.model.SpringAIModels;
import org.springframework.ai.model.google.genai.autoconfigure.chat.GoogleGenAiChatProperties;
import org.springframework.ai.model.google.genai.autoconfigure.chat.GoogleGenAiConnectionProperties;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import java.io.IOException;

/**
 * Customizes Google GenAI client and property binding for KrishiNova AI:
 * - Normalizes GEMINI_API_KEY and GEMINI_MODEL (handles quotes, whitespace, leading slashes, blank env values).
 * - Configures explicit Gemini Developer API version (v1beta/v1) via HttpOptions.
 * - Exposes an alternate-version fallback ChatClient.Builder when API version is in auto mode.
 */
@Configuration
@ConditionalOnProperty(
        name = SpringAIModelProperties.CHAT_MODEL,
        havingValue = SpringAIModels.GOOGLE_GEN_AI,
        matchIfMissing = true
)
public class GeminiClientConfig {

    private static final Logger log = LoggerFactory.getLogger(GeminiClientConfig.class);

    @Bean
    static BeanPostProcessor geminiPropertiesSanitizer() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
                if (bean instanceof GoogleGenAiConnectionProperties connectionProps) {
                    if (connectionProps.getApiKey() != null) {
                        connectionProps.setApiKey(GeminiConfigSupport.sanitizeValue(connectionProps.getApiKey()));
                    }
                } else if (bean instanceof GoogleGenAiChatProperties chatProps) {
                    chatProps.setModel(GeminiConfigSupport.normalizeModelName(chatProps.getModel()));
                }
                return bean;
            }
        };
    }

    @Bean
    @ConditionalOnMissingBean
    public Client googleGenAiClient(
            GoogleGenAiConnectionProperties properties,
            @Value("${app.assistant.gemini.api-version:}") String configuredApiVersion) throws IOException {
        String apiVersion = GeminiConfigSupport.resolvePrimaryApiVersion(configuredApiVersion);
        return buildGenAiClient(properties, apiVersion);
    }

    @Bean
    public GeminiFallbackSupport geminiFallbackSupport(
            GoogleGenAiConnectionProperties connectionProperties,
            GoogleGenAiChatProperties chatProperties,
            ObjectProvider<ToolCallingManager> toolCallingManagerProvider,
            @Value("${app.assistant.gemini.api-version:}") String configuredApiVersion) {
        String primaryVersion = GeminiConfigSupport.resolvePrimaryApiVersion(configuredApiVersion);
        String sanitizedKey = GeminiConfigSupport.sanitizeValue(connectionProperties.getApiKey());

        if (connectionProperties.isVertexAi()
                || GeminiConfigSupport.isPlaceholderOrBlank(sanitizedKey)
                || GeminiConfigSupport.hasExplicitApiVersion(configuredApiVersion)) {
            return new GeminiFallbackSupport(primaryVersion, null, null);
        }

        String fallbackVersion = GeminiConfigSupport.alternateApiVersion(primaryVersion);
        try {
            Client fallbackClient = Client.builder()
                    .apiKey(sanitizedKey)
                    .httpOptions(HttpOptions.builder().apiVersion(fallbackVersion).build())
                    .build();

            GoogleGenAiChatModel.Builder modelBuilder = GoogleGenAiChatModel.builder()
                    .genAiClient(fallbackClient)
                    .options(chatProperties.toOptions());
            ToolCallingManager toolCallingManager = toolCallingManagerProvider.getIfAvailable();
            if (toolCallingManager != null) {
                modelBuilder.toolCallingManager(toolCallingManager);
            }

            return new GeminiFallbackSupport(
                    primaryVersion,
                    fallbackVersion,
                    ChatClient.builder(modelBuilder.build())
            );
        } catch (RuntimeException ex) {
            log.warn("Unable to initialize alternate Gemini API version {} fallback client: {}",
                    fallbackVersion, ex.getClass().getSimpleName());
            return new GeminiFallbackSupport(primaryVersion, null, null);
        }
    }

    private Client buildGenAiClient(GoogleGenAiConnectionProperties properties, String apiVersion) throws IOException {
        Client.Builder builder = Client.builder();

        String sanitizedKey = GeminiConfigSupport.sanitizeValue(properties.getApiKey());
        boolean hasApiKey = StringUtils.hasText(sanitizedKey);
        boolean hasProject = StringUtils.hasText(properties.getProjectId());
        boolean hasLocation = StringUtils.hasText(properties.getLocation());
        boolean hasVertexConfig = hasProject && hasLocation;

        if (properties.isVertexAi()) {
            if (!hasVertexConfig) {
                throw new IllegalStateException(
                        "Vertex AI mode requires both 'project-id' and 'location' to be configured.");
            }
            configureVertexAi(builder, properties);
            return builder.build();
        }

        if (hasApiKey) {
            builder.apiKey(sanitizedKey)
                    .httpOptions(HttpOptions.builder().apiVersion(apiVersion).build());
            return builder.build();
        }

        if (hasVertexConfig) {
            configureVertexAi(builder, properties);
            return builder.build();
        }

        throw new IllegalStateException("Incomplete Google GenAI configuration: Provide 'api-key' for Gemini API "
                + "or 'project-id' and 'location' for Vertex AI.");
    }

    private void configureVertexAi(Client.Builder builder, GoogleGenAiConnectionProperties props) throws IOException {
        builder.project(props.getProjectId()).location(props.getLocation()).vertexAI(true);
        if (props.getCredentialsUri() != null) {
            try (var is = props.getCredentialsUri().getInputStream()) {
                builder.credentials(GoogleCredentials.fromStream(is));
            }
        }
    }

    /**
     * Holds the active primary Gemini API version and optional alternate-version ChatClient builder
     * used only if the primary endpoint returns HTTP 404 in auto API-version mode.
     */
    public record GeminiFallbackSupport(
            String primaryApiVersion,
            String fallbackApiVersion,
            ChatClient.Builder fallbackChatClientBuilder) {
    }
}
