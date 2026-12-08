package com.crickethub.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("prod")
public class ProductionConfigValidator {

    private static final Logger log = LoggerFactory.getLogger(ProductionConfigValidator.class);
    private static final String DEV_DEFAULT_JWT = "CricketHubDevOnlySecretKeyChangeInProduction2026Minimum32Bytes!";

    @Value("${app.jwt.secret:}")
    private String jwtSecret;

    @Value("${spring.datasource.password:}")
    private String dbPassword;

    @Value("${app.otp.dev-mode:false}")
    private boolean otpDevMode;

    @Value("${app.jwt.cookie-secure:true}")
    private boolean cookieSecure;

    @Value("${app.demo-data.enabled:false}")
    private boolean demoDataEnabled;

    @Value("${app.cors.allowed-origins:}")
    private String corsAllowedOrigins;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @PostConstruct
    public void validateProductionConfig() {
        if (jwtSecret == null || jwtSecret.isBlank() || jwtSecret.length() < 32 || DEV_DEFAULT_JWT.equals(jwtSecret)) {
            throw new IllegalStateException("Production startup blocked: JWT_SECRET must be set to a unique 32+ character secret.");
        }
        if (dbPassword == null || dbPassword.isBlank()) {
            throw new IllegalStateException("Production startup blocked: DB_PASSWORD must be configured.");
        }
        if (otpDevMode) {
            throw new IllegalStateException("Production startup blocked: app.otp.dev-mode must be false in prod.");
        }
        if (!cookieSecure) {
            throw new IllegalStateException("Production startup blocked: app.jwt.cookie-secure must be true in prod.");
        }
        if (demoDataEnabled) {
            throw new IllegalStateException("Production startup blocked: app.demo-data.enabled must be false in prod.");
        }
        if (corsAllowedOrigins == null || corsAllowedOrigins.isBlank() || corsAllowedOrigins.contains("*")) {
            throw new IllegalStateException("Production startup blocked: app.cors.allowed-origins must specify explicit origin(s).");
        }
        log.info("Production configuration validated. Persistent upload storage path: {}", uploadDir);
    }
}
