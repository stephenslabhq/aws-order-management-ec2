package com.chamtech.orders.shared.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class SensitiveConfigurationValidatorTest {

    private static final String VALID_JWT_SECRET = "test-only-jwt-secret-32-bytes-minimum";
    private static final String VALID_DB_PASSWORD = "test-only-database-password";
    private static final String VALID_ADMIN_PASSWORD = "test-only-admin-password";
    private static final String VALID_OPERATOR_PASSWORD = "test-only-operator-password";

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "replace-with-a-public-secret", "too-short"})
    void rejectsInvalidJwtSecrets(String jwtSecret) {
        runContext(jwtSecret, VALID_DB_PASSWORD, null, null, false, "JWT_SECRET");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "prefix-replace-with-database-password"})
    void rejectsInvalidDatabasePasswords(String databasePassword) {
        runContext(VALID_JWT_SECRET, databasePassword, null, null, false, "DB_PASSWORD");
    }

    @Test
    void rejectsLocalAdminPlaceholder() {
        runContext(
                VALID_JWT_SECRET,
                VALID_DB_PASSWORD,
                "replace-with-a-strong-local-admin-password",
                VALID_OPERATOR_PASSWORD,
                true,
                "LOCAL_ADMIN_PASSWORD"
        );
    }

    @Test
    void rejectsLocalOperatorPlaceholder() {
        runContext(
                VALID_JWT_SECRET,
                VALID_DB_PASSWORD,
                VALID_ADMIN_PASSWORD,
                "replace-with-a-strong-local-operator-password",
                true,
                "LOCAL_OPERATOR_PASSWORD"
        );
    }

    @Test
    void acceptsControlledTestValuesOutsideLocalProfile() {
        contextRunner(VALID_JWT_SECRET, VALID_DB_PASSWORD, null, null, false)
                .run(context -> assertThat(context).hasNotFailed());
    }

    @Test
    void acceptsValidLocalValues() {
        contextRunner(
                VALID_JWT_SECRET,
                VALID_DB_PASSWORD,
                VALID_ADMIN_PASSWORD,
                VALID_OPERATOR_PASSWORD,
                true
        ).run(context -> assertThat(context).hasNotFailed());
    }

    private void runContext(
            String jwtSecret,
            String databasePassword,
            String adminPassword,
            String operatorPassword,
            boolean localProfile,
            String expectedVariableName
    ) {
        contextRunner(jwtSecret, databasePassword, adminPassword, operatorPassword, localProfile)
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(rootCause(context.getStartupFailure()))
                            .isInstanceOf(IllegalStateException.class)
                            .hasMessageStartingWith(expectedVariableName)
                            .hasMessageNotContaining("replace-with");
                });
    }

    private ApplicationContextRunner contextRunner(
            String jwtSecret,
            String databasePassword,
            String adminPassword,
            String operatorPassword,
            boolean localProfile
    ) {
        ApplicationContextRunner runner = new ApplicationContextRunner()
                .withBean(SensitiveConfigurationValidator.class)
                .withPropertyValues(
                        "app.security.jwt-secret=" + jwtSecret,
                        "spring.datasource.password=" + databasePassword
                );

        if (localProfile) {
            runner = runner
                    .withInitializer(context -> context.getEnvironment().setActiveProfiles("local"))
                    .withPropertyValues(
                            "app.local-admin.password=" + adminPassword,
                            "app.local-operator.password=" + operatorPassword
                    );
        }
        return runner;
    }

    private Throwable rootCause(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }
}
