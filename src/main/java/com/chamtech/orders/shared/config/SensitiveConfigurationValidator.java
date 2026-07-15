package com.chamtech.orders.shared.config;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.Ordered;
import org.springframework.core.PriorityOrdered;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
public final class SensitiveConfigurationValidator
        implements BeanFactoryPostProcessor, EnvironmentAware, PriorityOrdered {

    private static final int MINIMUM_JWT_SECRET_BYTES = 32;

    private Environment environment;

    @Override
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) throws BeansException {
        validateRequired("JWT_SECRET", environment.getProperty("app.security.jwt-secret"));
        validateJwtLength(environment.getProperty("app.security.jwt-secret"));
        validateRequired("DB_PASSWORD", environment.getProperty("spring.datasource.password"));

        if (environment.acceptsProfiles(Profiles.of("local"))) {
            validateRequired("LOCAL_ADMIN_PASSWORD", environment.getProperty("app.local-admin.password"));
            validateRequired("LOCAL_OPERATOR_PASSWORD", environment.getProperty("app.local-operator.password"));
        }
    }

    private static void validateRequired(String variableName, String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(variableName + " must be configured with a non-blank value");
        }
        if (value.toLowerCase(Locale.ROOT).contains("replace-with")) {
            throw new IllegalStateException(variableName + " must not use a public placeholder");
        }
    }

    private static void validateJwtLength(String value) {
        if (value != null && !value.isBlank()
                && value.getBytes(StandardCharsets.UTF_8).length < MINIMUM_JWT_SECRET_BYTES) {
            throw new IllegalStateException("JWT_SECRET must contain at least 32 UTF-8 bytes");
        }
    }
}
