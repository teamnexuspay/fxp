package com.nexuspay.fxp.pricing.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.Instant;

public record Quote(
    String quoteId,
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC") Instant issuedDateTime,
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss'Z'", timezone = "UTC") Instant expiryDateTime,
    String fxpFinInstIdType,
    String fxpFinInstId,
    @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal exchangeRate,
    DebtorAgent debtorAgent,
    IntermediaryAgent intermediaryAgent1,
    IntermediaryAgentAccount intermediaryAgent1Account,
    IntermediaryAgent intermediaryAgent2,
    IntermediaryAgentAccount intermediaryAgent2Account,
    CreditorAgent creditorAgent
) {}
