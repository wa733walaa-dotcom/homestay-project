package com.homestay.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Migrate legacy {@code confirmed} bookings to {@code paid} for the new payment flow.
 */
@Component
public class BookingLegacyStatusMigrator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BookingLegacyStatusMigrator.class);

    private final JdbcTemplate jdbcTemplate;

    public BookingLegacyStatusMigrator(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            int n = jdbcTemplate.update("UPDATE booking SET status = 'paid' WHERE status = 'confirmed'");
            if (n > 0) {
                log.info("Updated {} booking rows from confirmed to paid", n);
            }
        } catch (Exception e) {
            log.debug("Booking status migration skipped: {}", e.getMessage());
        }
    }
}
