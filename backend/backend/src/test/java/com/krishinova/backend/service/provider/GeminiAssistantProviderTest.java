package com.krishinova.backend.service.provider;

import com.google.genai.errors.ClientException;
import com.google.genai.errors.GenAiIOException;
import com.google.genai.errors.ServerException;
import com.krishinova.backend.config.AssistantPromptConfig;
import com.krishinova.backend.exception.RateLimitException;
import com.krishinova.backend.exception.ServiceUnavailableException;
import com.krishinova.backend.service.provider.AssistantProvider.AssistantReply;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

import java.net.SocketTimeoutException;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeminiAssistantProviderTest {

    private static ChatModel stubChatModel(
            AtomicReference<Prompt> capturedPrompt,
            Function<Prompt, ChatResponse> handler) {
        return prompt -> {
            if (capturedPrompt != null) {
                capturedPrompt.set(prompt);
            }
            return handler.apply(prompt);
        };
    }

    private GeminiAssistantProvider configuredProvider(ChatModel chatModel) {
        return new GeminiAssistantProvider(
                ChatClient.builder(chatModel),
                "test-gemini-api-key",
                "gemini-2.5-flash"
        );
    }

    @Test
    void generateReply_returnsGeminiReplyWithFarmingSystemPrompt() {
        AtomicReference<Prompt> capturedPrompt = new AtomicReference<>();
        ChatModel chatModel = stubChatModel(capturedPrompt, prompt -> new ChatResponse(List.of(
                new Generation(new AssistantMessage(
                        "For paddy cultivation in Odisha, share your soil pH and season (Kharif/Rabi) for tailored guidance."
                ))
        )));

        GeminiAssistantProvider provider = configuredProvider(chatModel);
        assertTrue(provider.isConfigured());

        AssistantReply reply = provider.generateReply(10L, "Which crop is suitable for my soil?", "en");

        assertEquals(GeminiAssistantProvider.PROVIDER_SOURCE, reply.providerSource());
        assertTrue(reply.reply().contains("paddy cultivation"));

        Prompt sentPrompt = capturedPrompt.get();
        assertTrue(sentPrompt.getSystemMessage().getText().contains("KrishiNova AI"));
        assertTrue(sentPrompt.getSystemMessage().getText().contains("English, Hindi"));
        assertTrue(sentPrompt.getSystemMessage().getText().contains("Odia"));
        assertEquals(
                AssistantPromptConfig.buildUserPrompt("Which crop is suitable for my soil?", "en"),
                sentPrompt.getUserMessage().getText()
        );
    }

    @Test
    void generateReply_rejectsMissingPlaceholderOrUnwiredClient() {
        ChatModel unusedModel = stubChatModel(null, prompt -> new ChatResponse(List.of()));

        GeminiAssistantProvider missingKey = new GeminiAssistantProvider(
                ChatClient.builder(unusedModel), "", "gemini-2.5-flash");
        assertFalse(missingKey.isConfigured());
        assertThrows(ServiceUnavailableException.class,
                () -> missingKey.generateReply(1L, "Hello", "en"));

        GeminiAssistantProvider placeholderKey = new GeminiAssistantProvider(
                ChatClient.builder(unusedModel), "your_google_gemini_api_key", "gemini-2.5-flash");
        assertFalse(placeholderKey.isConfigured());
        assertThrows(ServiceUnavailableException.class,
                () -> placeholderKey.generateReply(1L, "Hello", "en"));

        GeminiAssistantProvider nullBuilder = new GeminiAssistantProvider(
                (ChatClient.Builder) null, "valid-looking-key", "gemini-2.5-flash");
        assertFalse(nullBuilder.isConfigured());
        assertThrows(ServiceUnavailableException.class,
                () -> nullBuilder.generateReply(1L, "Hello", "en"));
    }

    @Test
    void generateReply_mapsInvalidKeyQuotaTimeoutAndServerErrorsSafely() {
        GeminiAssistantProvider authErrorProvider = configuredProvider(stubChatModel(null, prompt -> {
            throw new ClientException(401, "UNAUTHENTICATED", "API key not valid");
        }));
        ServiceUnavailableException authEx = assertThrows(ServiceUnavailableException.class,
                () -> authErrorProvider.generateReply(1L, "Wheat sowing time?", "en"));
        assertTrue(authEx.getMessage().contains("GEMINI_API_KEY"));
        assertFalse(authEx.getMessage().contains("test-gemini-api-key"));

        GeminiAssistantProvider quotaProvider = configuredProvider(stubChatModel(null, prompt -> {
            throw new ClientException(429, "RESOURCE_EXHAUSTED", "Quota exceeded");
        }));
        assertThrows(RateLimitException.class,
                () -> quotaProvider.generateReply(2L, "Rice fertilizer schedule?", "hi"));

        GeminiAssistantProvider timeoutProvider = configuredProvider(stubChatModel(null, prompt -> {
            throw new GenAiIOException("Read timed out", new SocketTimeoutException("Read timed out"));
        }));
        ServiceUnavailableException timeoutEx = assertThrows(ServiceUnavailableException.class,
                () -> timeoutProvider.generateReply(3L, "Irrigation schedule?", "or"));
        assertTrue(timeoutEx.getMessage().toLowerCase().contains("timed out"));

        GeminiAssistantProvider serverErrProvider = configuredProvider(stubChatModel(null, prompt -> {
            throw new ServerException(503, "UNAVAILABLE", "Backend overloaded");
        }));
        assertThrows(ServiceUnavailableException.class,
                () -> serverErrProvider.generateReply(4L, "Crop rotation?", "en"));
    }

    @Test
    void generateReply_handlesLiveWeatherQuestionGracefullyWithoutWeatherApiKey() {
        AtomicReference<Prompt> capturedPrompt = new AtomicReference<>();
        ChatModel chatModel = stubChatModel(capturedPrompt, prompt -> new ChatResponse(List.of(
                new Generation(new AssistantMessage(
                        "I cannot access live weather readings in chat right now. Please check your local forecast or the Weather page before spraying, and avoid spraying during expected rain or strong winds."
                ))
        )));

        GeminiAssistantProvider provider = configuredProvider(chatModel);
        AssistantReply reply = provider.generateReply(
                11L,
                "What is today's live weather in Cuttack and can I spray fungicide on paddy?",
                "en"
        );

        assertEquals(GeminiAssistantProvider.PROVIDER_SOURCE, reply.providerSource());
        assertTrue(reply.reply().contains("cannot access live weather readings"));
        assertTrue(capturedPrompt.get().getSystemMessage().getText()
                .contains("NEVER invent or fabricate current live weather readings"));
    }

    @Test
    void generateReply_retriesAlternateApiVersionOn404AndSucceeds() {
        ChatModel failingV1BetaModel = stubChatModel(null, prompt -> {
            throw new RuntimeException("Failed to generate content",
                    new ClientException(404, "", "models/gemini-2.5-flash is not found for API version v1beta"));
        });
        ChatModel workingV1Model = stubChatModel(null, prompt -> new ChatResponse(List.of(
                new Generation(new AssistantMessage("Apply balanced NPK based on your soil health card."))
        )));

        GeminiAssistantProvider provider = new GeminiAssistantProvider(
                ChatClient.builder(failingV1BetaModel),
                "test-gemini-api-key",
                "gemini-2.5-flash",
                "v1beta",
                "v1",
                ChatClient.builder(workingV1Model)
        );

        AssistantReply reply = provider.generateReply(12L, "Wheat fertilizer advice?", "en");
        assertEquals(GeminiAssistantProvider.PROVIDER_SOURCE, reply.providerSource());
        assertTrue(reply.reply().contains("balanced NPK"));
    }

    @Test
    void generateReply_maps404AfterFallbackExhaustedAndSanitizesSecrets() {
        ChatModel failingPrimary = stubChatModel(null, prompt -> {
            throw new RuntimeException("Failed to generate content",
                    new ClientException(404, "", "models/gemini-2.5-flash not found for v1beta"));
        });
        ChatModel failingFallback = stubChatModel(null, prompt -> {
            throw new RuntimeException("Failed to generate content",
                    new ClientException(404, "", "models/gemini-2.5-flash not found for v1; key=test-gemini-api-key"));
        });

        GeminiAssistantProvider provider = new GeminiAssistantProvider(
                ChatClient.builder(failingPrimary),
                "test-gemini-api-key",
                " \"/gemini-2.5-flash\" ",
                "v1beta",
                "v1",
                ChatClient.builder(failingFallback)
        );

        ServiceUnavailableException ex = assertThrows(ServiceUnavailableException.class,
                () -> provider.generateReply(13L, "Crop advice?", "en"));
        assertTrue(ex.getMessage().contains("HTTP 404"));
        assertTrue(ex.getMessage().contains("gemini-2.5-flash"));
        assertTrue(ex.getMessage().contains("GEMINI_MODEL"));
        assertFalse(ex.getMessage().contains("test-gemini-api-key"));

        String sanitized = provider.sanitizeProviderMessage(
                "Error calling https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=test-gemini-api-key with test-gemini-api-key");
        assertFalse(sanitized.contains("test-gemini-api-key"));
        assertTrue(sanitized.contains("[URL_REDACTED]") || sanitized.contains("[REDACTED]"));
    }

    @Test
    void generateReply_rejectsEmptyResponseFromGemini() {
        GeminiAssistantProvider emptyReplyProvider = configuredProvider(stubChatModel(
                null,
                prompt -> new ChatResponse(List.of(new Generation(new AssistantMessage("   "))))
        ));

        assertThrows(ServiceUnavailableException.class,
                () -> emptyReplyProvider.generateReply(5L, "How to improve soil organic carbon?", "en"));
    }
}
