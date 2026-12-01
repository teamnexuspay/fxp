package com.nexuspay.fxp.pricing;

import java.math.BigDecimal;

public record FxRate(
        String sourceCurrency,
        String destinationCurrency,
        String rateId,
        String provider,
        BigDecimal exchangeRate
) {
}
