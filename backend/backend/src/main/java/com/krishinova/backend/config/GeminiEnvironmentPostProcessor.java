package com.krishinova.backend.config;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.util.StringUtils;

import java.util.Map;

/**
 * Ensures Spring AI Google GenAI auto-configuration stays safely disabled when GEMINI_API_KEY
 * is not provided, preventing startup failures in local/test runs while activating natively
 * as soon as GEMINI_API_KEY is supplied.
 */
public class GeminiEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    private static final String PROPERTY_SOURCE_NAME = "krishinovaGeminiGuard";

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (environment.containsProperty("spring.ai.model.chat")) {
            return;
        }
        String resolvedKey = environment.getProperty("spring.ai.google.genai.api-key", "");
        if (!StringUtils.hasText(resolvedKey)) {
            resolvedKey = environment.getProperty("GEMINI_API_KEY", "");
        }
        if (GeminiConfigSupport.isPlaceholderOrBlank(resolvedKey)) {
            environment.getPropertySources().addLast(
                    new MapPropertySource(PROPERTY_SOURCE_NAME, Map.of(
                            "spring.ai.model.chat", "none",
                            "spring.ai.chat.client.enabled", "false"
                    ))
            );
        }
    }
}
