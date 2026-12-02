package com.nexuspay.fxp.pricing.service;

import java.math.BigDecimal;

public record QuoteCalculationResult(
    BigDecimal sourceAmount,
    BigDecimal destinationInterbankAmount,
    BigDecimal destinationPspFee,
    BigDecimal beneficiaryAmount
) {}
