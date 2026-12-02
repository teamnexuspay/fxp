package com.nexuspay.fxp.pricing.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;

public record CreditorAccountAmount(
    @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount,
    String currency
) {}
