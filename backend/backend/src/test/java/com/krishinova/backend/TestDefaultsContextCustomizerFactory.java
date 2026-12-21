package com.krishinova.backend;

import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.test.context.ContextConfigurationAttributes;
import org.springframework.test.context.ContextCustomizer;
import org.springframework.test.context.ContextCustomizerFactory;
import org.springframework.test.context.MergedContextConfiguration;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Provides non-secret test defaults (local test DB URL/username and a test-only JWT secret)
 * at lowest property precedence so src/main/resources/application.properties is never shadowed.
 */
public class TestDefaultsContextCustomizerFactory implements ContextCustomizerFactory {

    @Override
    public ContextCustomizer createContextCustomizer(
            Class<?> testClass,
            List<ContextConfigurationAttributes> configAttributes) {
        return new TestDefaultsCustomizer();
    }

    private static final class TestDefaultsCustomizer implements ContextCustomizer {

        @Override
        public void customizeContext(
                ConfigurableApplicationContext context,
                MergedContextConfiguration mergedConfig) {
            Map<String, Object> defaults = new HashMap<>();
            var env = context.getEnvironment();

            if (!hasText(env.getProperty("DB_URL"))) {
                defaults.put("DB_URL", "jdbc:postgresql://localhost:5432/krishinova_db");
            }
            if (!hasText(env.getProperty("DB_USERNAME"))) {
                defaults.put("DB_USERNAME", "postgres");
            }
            if (!hasText(env.getProperty("JWT_SECRET"))) {
                defaults.put("JWT_SECRET", "KrishiNovaAutomatedTestJwtSecretKeyAtLeast32BytesLong2026!");
            }
            if (!hasText(env.getProperty("SWAGGER_ENABLED"))) {
                defaults.put("SWAGGER_ENABLED", "true");
            }

            if (!defaults.isEmpty()) {
                env.getPropertySources().addLast(new MapPropertySource("krishinovaTestDefaults", defaults));
            }
        }

        private boolean hasText(String value) {
            return value != null && !value.isBlank();
        }

        @Override
        public boolean equals(Object obj) {
            return obj instanceof TestDefaultsCustomizer;
        }

        @Override
        public int hashCode() {
            return TestDefaultsCustomizer.class.hashCode();
        }
    }
}
