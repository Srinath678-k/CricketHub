package com.crickethub.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

/**
 * Safely migrates existing MySQL schemas where Hibernate ddl-auto=update does not relax
 * existing NOT NULL constraints (such as users.email becoming optional for legacy accounts).
 * Preserves all existing users and data.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class MySqlSchemaMigrationRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MySqlSchemaMigrationRunner.class);

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;

    public MySqlSchemaMigrationRunner(DataSource dataSource, JdbcTemplate jdbcTemplate) {
        this.dataSource = dataSource;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        try (Connection conn = dataSource.getConnection()) {
            String product = conn.getMetaData().getDatabaseProductName();
            if (product == null || !product.toLowerCase().contains("mysql")) {
                return;
            }
            String schema = conn.getCatalog();
            if (schema == null || schema.isBlank()) {
                return;
            }

            String isNullable = jdbcTemplate.query(
                "SELECT IS_NULLABLE FROM INFORMATION_SCHEMA.COLUMNS "
                    + "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = 'users' AND COLUMN_NAME = 'email'",
                rs -> rs.next() ? rs.getString(1) : null,
                schema
            );

            if ("NO".equalsIgnoreCase(isNullable)) {
                jdbcTemplate.execute("ALTER TABLE users MODIFY COLUMN email VARCHAR(150) NULL");
                log.info("Migrated MySQL users.email column to NULLABLE for optional-email user accounts.");
            }

            Integer nullVerified = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE phone_verified IS NULL",
                Integer.class
            );
            if (nullVerified != null && nullVerified > 0) {
                jdbcTemplate.update("UPDATE users SET phone_verified = FALSE WHERE phone_verified IS NULL");
                log.info("Initialized phone_verified=false for {} existing user row(s).", nullVerified);
            }

            String clientDeliveryCol = jdbcTemplate.query(
                "SELECT COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS "
                    + "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = 'ball_deliveries' AND COLUMN_NAME = 'client_delivery_id'",
                rs -> rs.next() ? rs.getString(1) : null,
                schema
            );
            if (clientDeliveryCol == null) {
                jdbcTemplate.execute(
                    "ALTER TABLE ball_deliveries ADD COLUMN client_delivery_id VARCHAR(64) NULL, "
                        + "ADD CONSTRAINT uk_innings_client_delivery UNIQUE (innings_id, client_delivery_id)"
                );
                log.info("Added client_delivery_id column and unique constraint to ball_deliveries.");
            }
        } catch (Exception ex) {
            log.warn("Skipped optional MySQL column migration check: {}", ex.getMessage());
        }
    }
}
