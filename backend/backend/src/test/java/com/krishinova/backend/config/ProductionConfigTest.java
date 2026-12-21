package com.krishinova.backend.config;

import com.krishinova.backend.security.CustomAccessDeniedHandler;
import com.krishinova.backend.security.CustomAuthenticationEntryPoint;
import com.krishinova.backend.security.JwtAuthenticationFilter;
import com.krishinova.backend.security.JwtService;
import com.krishinova.backend.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.core.env.Environment;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class ProductionConfigTest {

    @Test
    void databaseValidator_rejectsMissingUrlCredentialsAndNonJdbcNeonPrefix() {
        DataSourceProperties missingUrl = new DataSourceProperties();
        missingUrl.setUsername("neon_user");
        missingUrl.setPassword("secret");
        IllegalStateException missingUrlEx = assertThrows(IllegalStateException.class,
                () -> DatabaseConfigurationValidator.validate(missingUrl));
        assertTrue(missingUrlEx.getMessage().contains("DB_URL"));

        DataSourceProperties rawPostgresUrl = new DataSourceProperties();
        rawPostgresUrl.setUrl("postgresql://user:pass@ep-demo.us-east-2.aws.neon.tech/krishinova_db?sslmode=require");
        rawPostgresUrl.setUsername("neon_user");
        rawPostgresUrl.setPassword("secret");
        IllegalStateException prefixEx = assertThrows(IllegalStateException.class,
                () -> DatabaseConfigurationValidator.validate(rawPostgresUrl));
        assertTrue(prefixEx.getMessage().contains("jdbc:postgresql://"));

        DataSourceProperties missingPassword = new DataSourceProperties();
        missingPassword.setUrl("jdbc:postgresql://ep-demo.us-east-2.aws.neon.tech/krishinova_db?sslmode=require");
        missingPassword.setUsername("neon_user");
        missingPassword.setPassword("");
        IllegalStateException credsEx = assertThrows(IllegalStateException.class,
                () -> DatabaseConfigurationValidator.validate(missingPassword));
        assertTrue(credsEx.getMessage().contains("DB_PASSWORD"));

        DataSourceProperties validNeon = new DataSourceProperties();
        validNeon.setUrl("jdbc:postgresql://ep-demo.us-east-2.aws.neon.tech/krishinova_db?sslmode=require");
        validNeon.setUsername("neon_user");
        validNeon.setPassword("strong-db-pass");
        DatabaseConfigurationValidator.validate(validNeon);
    }

    @Test
    void jwtService_rejectsMissingShortWeakAndPlaceholderSecrets() {
        MockEnvironment prodEnv = new MockEnvironment();

        assertThrows(IllegalStateException.class, () -> new JwtService("", 86400, prodEnv));
        assertThrows(IllegalStateException.class, () -> new JwtService("too-short-secret", 86400, prodEnv));
        assertThrows(IllegalStateException.class,
                () -> new JwtService("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa", 86400, prodEnv));
        assertThrows(IllegalStateException.class,
                () -> new JwtService("replace_with_a_strong_random_secret_at_least_32_characters_long", 86400, prodEnv));
        assertThrows(IllegalStateException.class,
                () -> new JwtService("KrishiNovaDevOnlySecretKeyChangeInProduction2026MustBeAtLeast32Bytes", 86400, prodEnv));

        Environment devEnv = new MockEnvironment().withProperty("dummy", "1");
        ((MockEnvironment) devEnv).setActiveProfiles("dev");
        JwtService devService = new JwtService(
                "KrishiNovaLocalDevOnlySecretKeyForDevelopment2026MustBe32Bytes", 86400, devEnv);
        assertNotNull(devService);

        JwtService prodService = new JwtService(
                "KrishiNovaProdSecret!8vQxZ2mN9pL4wK7jR3tY6uB1cF5hG0sD", 86400, prodEnv);
        assertNotNull(prodService);
    }

    @Test
    void securityConfig_supportsCommaSeparatedOriginsRejectsWildcardAndProvidesBcryptEncoder() {
        SecurityConfig multiOriginConfig = new SecurityConfig(
                mock(JwtAuthenticationFilter.class),
                mock(CustomAuthenticationEntryPoint.class),
                mock(CustomAccessDeniedHandler.class),
                false,
                "https://krishinova.vercel.app/, http://localhost:5173, https://krishinova.vercel.app"
        );

        UrlBasedCorsConfigurationSource source =
                (UrlBasedCorsConfigurationSource) multiOriginConfig.corsConfigurationSource();
        CorsConfiguration cors = source.getCorsConfigurations().get("/**");
        assertNotNull(cors);
        assertEquals(List.of("https://krishinova.vercel.app", "http://localhost:5173"), cors.getAllowedOrigins());
        assertTrue(Boolean.TRUE.equals(cors.getAllowCredentials()));

        assertThrows(IllegalStateException.class, () -> new SecurityConfig(
                mock(JwtAuthenticationFilter.class),
                mock(CustomAuthenticationEntryPoint.class),
                mock(CustomAccessDeniedHandler.class),
                false,
                "https://krishinova.vercel.app, *"
        ));

        PasswordEncoder encoder = multiOriginConfig.passwordEncoder();
        assertInstanceOf(BCryptPasswordEncoder.class, encoder);
    }
}
