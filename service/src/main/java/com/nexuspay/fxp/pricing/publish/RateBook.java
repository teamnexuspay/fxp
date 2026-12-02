package com.nexuspay.fxp.pricing.publish;

import java.math.BigDecimal;
import java.util.List;

/** The corridors this FXP prices, with today's base rate (destination units per source unit). */
public interface RateBook {

    /** One corridor: countries, currencies, the FXP's accounts at the two SAPs, and the base rate. */
    record Line(String sourceCountry, String sourceCurrency, String destinationCountry, String destinationCurrency,
                String sourceAccount, String destinationAccount, BigDecimal baseRate) {
        public String corridor() {
            return sourceCountry + "/" + sourceCurrency + " -> " + destinationCountry + "/" + destinationCurrency;
        }
    }

    List<Line> lines();
}
