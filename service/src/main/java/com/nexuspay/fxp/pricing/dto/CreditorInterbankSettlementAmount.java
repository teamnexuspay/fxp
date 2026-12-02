package com.nexuspay.fxp.pricing.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;

public record CreditorInterbankSettlementAmount(
    @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount,
    String currency
) {}
