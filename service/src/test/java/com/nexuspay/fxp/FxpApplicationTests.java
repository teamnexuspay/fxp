package com.nexuspay.fxp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.nexuspay.fxp.pricing.controller.QuoteController;
import com.nexuspay.fxp.pricing.publish.RateBook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

/** Starts the whole service on the in-memory database, as every mode runs. */
@SpringBootTest
class FxpApplicationTests {

    @Autowired
    ApplicationContext context;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    RateBook book;

    @Test
    void startsWithMigrationsSeedAndStandIn() {
        // Flyway's V1 ran (message_log exists) and the JPA tables were seeded.
        assertEquals(0, jdbc.queryForObject("select count(*) from message_log", Integer.class));
        assertEquals(1, context.getBeanNamesForType(QuoteController.class).length);
        // The rate book of the configured provider (ATLSGB2LXXX): the 5 seeded corridors.
        assertEquals(5, book.lines().size());
    }
}
