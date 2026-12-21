package com.krishinova.backend.config;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import java.util.Locale;

/**
 * Validates required PostgreSQL datasource settings before HikariDataSource initializes,
 * ensuring missing production DB environment variables fail fast with an actionable message.
 */
@Configuration
@ConditionalOnClass(DataSourceProperties.class)
public class DatabaseConfigurationValidator {

    @Bean
    static BeanPostProcessor dataSourcePropertiesValidator() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
                if (bean instanceof DataSourceProperties properties) {
                    validate(properties);
                }
                return bean;
            }
        };
    }

    public static void validate(DataSourceProperties properties) {
        if (properties == null) {
            throw new IllegalStateException(
                    "Database configuration is missing: set DB_URL, DB_USERNAME, and DB_PASSWORD environment variables.");
        }

        String url = properties.getUrl() == null ? "" : properties.getUrl().trim();
        if (!StringUtils.hasText(url)) {
            throw new IllegalStateException(
                    "Database configuration is missing: set DB_URL (e.g., jdbc:postgresql://<host>:5432/<db>?sslmode=require), DB_USERNAME, and DB_PASSWORD environment variables.");
        }

        String lowerUrl = url.toLowerCase(Locale.ROOT);
        if (lowerUrl.startsWith("postgres://") || lowerUrl.startsWith("postgresql://")) {
            throw new IllegalStateException(
                    "Invalid DB_URL format: JDBC URL must start with 'jdbc:postgresql://' rather than 'postgres://' or 'postgresql://'.");
        }

        if (!StringUtils.hasText(properties.getUsername()) || !StringUtils.hasText(properties.getPassword())) {
            throw new IllegalStateException(
                    "Database credentials are missing: set DB_USERNAME and DB_PASSWORD environment variables.");
        }
    }
}
