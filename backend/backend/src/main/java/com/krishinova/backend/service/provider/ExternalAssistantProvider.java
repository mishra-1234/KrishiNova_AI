package com.krishinova.backend.service.provider;

import com.krishinova.backend.exception.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

@Component
public class ExternalAssistantProvider implements AssistantProvider {

    private static final Logger log = LoggerFactory.getLogger(ExternalAssistantProvider.class);

    private final RestClient restClient;
    private final boolean enabled;
    private final String baseUrl;

    public ExternalAssistantProvider(
            RestClient externalRestClient,
            @Value("${app.assistant.enabled:false}") boolean assistantEnabled,
            @Value("${app.ai.enabled:false}") boolean aiEnabled,
            @Value("${app.ai.base-url:}") String baseUrl) {
        this.restClient = externalRestClient;
        this.enabled = assistantEnabled || aiEnabled;
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
    }

    @Override
    public AssistantReply generateReply(Long userId, String message, String language) {
        if (!enabled || baseUrl.isBlank()) {
            throw new ServiceUnavailableException(
                    "AI assistant provider is not configured or currently unavailable.");
        }
        try {
            AssistantReply reply = restClient.post()
                    .uri(baseUrl + "/ai/assistant-chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "userId", userId,
                            "message", message,
                            "language", language
                    ))
                    .retrieve()
                    .body(AssistantReply.class);
            if (reply == null || reply.reply() == null || reply.reply().isBlank()) {
                throw new ServiceUnavailableException("AI assistant provider returned an empty response.");
            }
            return reply;
        } catch (RestClientException ex) {
            log.warn("AI assistant provider unavailable: {}", ex.getMessage());
            throw new ServiceUnavailableException("AI assistant provider is currently unavailable.");
        }
    }
}
