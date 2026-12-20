package com.krishinova.backend.config;

import com.google.genai.ApiClient;
import com.google.genai.Client;
import com.krishinova.backend.config.GeminiClientConfig.GeminiFallbackSupport;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.model.google.genai.autoconfigure.chat.GoogleGenAiChatAutoConfiguration;
import org.springframework.ai.model.google.genai.autoconfigure.chat.GoogleGenAiChatProperties;
import org.springframework.ai.model.google.genai.autoconfigure.chat.GoogleGenAiConnectionProperties;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeminiClientConfigTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(GoogleGenAiChatAutoConfiguration.class))
            .withUserConfiguration(GeminiClientConfig.class)
            .withBean(ToolCallingManager.class, () -> ToolCallingManager.builder().build());

    @Test
    void sanitizesQuotedPropertiesAndDefaultsBlankModelToGemini25Flash() {
        contextRunner
                .withPropertyValues(
                        "spring.ai.google.genai.api-key= \"test-gemini-key\" ",
                        "spring.ai.google.genai.chat.model=   ",
                        "spring.ai.google.genai.chat.temperature=0.4"
                )
                .run(context -> {
                    GoogleGenAiConnectionProperties conn = context.getBean(GoogleGenAiConnectionProperties.class);
                    GoogleGenAiChatProperties chat = context.getBean(GoogleGenAiChatProperties.class);
                    GeminiFallbackSupport fallback = context.getBean(GeminiFallbackSupport.class);

                    assertEquals("test-gemini-key", conn.getApiKey());
                    assertEquals("gemini-2.5-flash", chat.getModel());
                    assertEquals("v1beta", fallback.primaryApiVersion());
                    assertEquals("v1", fallback.fallbackApiVersion());
                    assertNotNull(fallback.fallbackChatClientBuilder());
                    assertNotNull(context.getBean(Client.class));
                    assertNotNull(context.getBean(GoogleGenAiChatModel.class));
                });
    }

    @Test
    void honorsExplicitApiVersionWithoutCreatingFallback() {
        contextRunner
                .withPropertyValues(
                        "spring.ai.google.genai.api-key=test-gemini-key",
                        "spring.ai.google.genai.chat.model=\"/gemini-2.5-flash\"",
                        "app.assistant.gemini.api-version=v1"
                )
                .run(context -> {
                    GoogleGenAiChatProperties chat = context.getBean(GoogleGenAiChatProperties.class);
                    GeminiFallbackSupport fallback = context.getBean(GeminiFallbackSupport.class);

                    assertEquals("gemini-2.5-flash", chat.getModel());
                    assertEquals("v1", fallback.primaryApiVersion());
                    assertNull(fallback.fallbackApiVersion());
                    assertNull(fallback.fallbackChatClientBuilder());
                });
    }

    @Test
    void chatModelTargetsExpectedGeminiEndpointPathAndHeaderWithoutDoubleSlash() throws Exception {
        AtomicReference<String> capturedPath = new AtomicReference<>();
        AtomicReference<String> capturedApiKeyHeader = new AtomicReference<>();
        AtomicReference<String> capturedBody = new AtomicReference<>();

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            capturedPath.set(exchange.getRequestURI().getPath());
            capturedApiKeyHeader.set(exchange.getRequestHeaders().getFirst("x-goog-api-key"));
            capturedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));

            String responseJson = """
                    {
                      "candidates": [
                        {
                          "content": {
                            "role": "model",
                            "parts": [{"text": "Paddy requires standing water during early vegetative growth."}]
                          },
                          "finishReason": "STOP"
                        }
                      ],
                      "modelVersion": "gemini-2.5-flash"
                    }
                    """;
            byte[] bytes = responseJson.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();

        try {
            int port = server.getAddress().getPort();
            ApiClient.setDefaultBaseUrls(Optional.of("http://127.0.0.1:" + port), Optional.empty());

            contextRunner
                    .withPropertyValues(
                            "spring.ai.google.genai.api-key=local-mock-gemini-key",
                            "spring.ai.google.genai.chat.model=gemini-2.5-flash",
                            "app.assistant.gemini.api-version=v1"
                    )
                    .run(context -> {
                        GoogleGenAiChatModel chatModel = context.getBean(GoogleGenAiChatModel.class);
                        String text = chatModel.call(new Prompt("How to manage water in paddy?"))
                                .getResult()
                                .getOutput()
                                .getText();

                        assertTrue(text.contains("Paddy requires standing water"));
                        assertEquals("/v1/models/gemini-2.5-flash:generateContent", capturedPath.get());
                        assertEquals("local-mock-gemini-key", capturedApiKeyHeader.get());
                        assertTrue(capturedBody.get().contains("How to manage water in paddy?"));
                    });
        } finally {
            ApiClient.setDefaultBaseUrls(Optional.empty(), Optional.empty());
            server.stop(0);
        }
    }
}
