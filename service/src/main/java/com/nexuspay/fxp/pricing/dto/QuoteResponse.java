package com.nexuspay.fxp.pricing.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.util.List;

public record QuoteResponse(
    String sourceCountry,
    String sourceCurrency,
    String destinationCountry,
    String destinationCurrency,
    String amountCurrency,
    @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount,
    String quoteRequestId,
    List<Quote> quotes
) {}
