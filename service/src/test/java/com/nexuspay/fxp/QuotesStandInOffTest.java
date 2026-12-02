package com.nexuspay.fxp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.nexuspay.fxp.pricing.controller.QuoteController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

/** With the stand-in off, fxp serves no quotes: quotes come from NexusPay. Own in-memory DB, not shared with other tests. */
@SpringBootTest(properties = {"fxp.quotes-stand-in.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:fxp_no_stand_in;DB_CLOSE_DELAY=-1;MODE=PostgreSQL"})
class QuotesStandInOffTest {

    @Autowired
    ApplicationContext context;

    @Test
    void quotesStandInCanBeSwitchedOff() {
        assertEquals(0, context.getBeanNamesForType(QuoteController.class).length);
    }
}
