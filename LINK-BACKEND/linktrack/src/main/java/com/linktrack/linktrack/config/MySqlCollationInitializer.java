package com.linktrack.linktrack.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

/**
 * Ensures MySQL {@code urls.short_code} and {@code urls.custom_alias} use binary (case-sensitive)
 * collation so Base62 codes like {@code abc123} and {@code ABC123} remain distinct.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MySqlCollationInitializer implements ApplicationRunner {

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        try (Connection connection = dataSource.getConnection()) {
            String product = connection.getMetaData().getDatabaseProductName();
            if (product == null || !product.toLowerCase().contains("mysql")) {
                return;
            }

            String collation = jdbcTemplate.queryForObject(
                    """
                    SELECT COLLATION_NAME
                    FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE()
                      AND TABLE_NAME = 'urls'
                      AND COLUMN_NAME = 'short_code'
                    """,
                    String.class
            );

            if (!"utf8mb4_bin".equalsIgnoreCase(collation)) {
                jdbcTemplate.execute("""
                        ALTER TABLE urls
                        MODIFY COLUMN short_code VARCHAR(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
                        MODIFY COLUMN custom_alias VARCHAR(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NULL
                        """);
                log.info("Updated urls.short_code and urls.custom_alias to utf8mb4_bin collation");
            }
        } catch (Exception ex) {
            log.warn("Could not verify/update MySQL binary collation on urls table: {}", ex.getMessage());
        }
    }
}
