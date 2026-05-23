package com.homestay.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * SQLite: add {@code active} column to listing (default 1 / published); skip if present.
 */
@Component
@Order(0)
public class ListingActiveColumnMigrator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ListingActiveColumnMigrator.class);

    private final JdbcTemplate jdbcTemplate;

    public ListingActiveColumnMigrator(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            List<Map<String, Object>> cols = jdbcTemplate.queryForList("PRAGMA table_info(listing)");
            boolean has = cols.stream()
                    .anyMatch(c -> "active".equalsIgnoreCase(String.valueOf(c.get("name"))));
            if (!has) {
                jdbcTemplate.execute("ALTER TABLE listing ADD COLUMN active INTEGER NOT NULL DEFAULT 1");
                log.info("Added listing.active column (default published)");
            }
        } catch (Exception e) {
            log.warn("listing.active migration skipped: {}", e.getMessage());
        }
    }
}
