package com.nexuspay.fxp.callback;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** NexusPay's PAYMENT_COMPLETED callback (spec 11.11): exactly these fields, no others. */
@JsonIgnoreProperties(ignoreUnknown = false)
public record PaymentCompleted(String eventType, String eventTime, String uetr, String completedAt,
                               Party source, Party destination, String exchangeRate, String fxpRateId) {

    /** One side of the payment. */
    @JsonIgnoreProperties(ignoreUnknown = false)
    public record Party(String currency, String amount, String pspId) { }

    /** The first missing or wrong field, or null when the body is complete. */
    String problem() {
        if (!"PAYMENT_COMPLETED".equals(eventType)) return "eventType must be PAYMENT_COMPLETED";
        if (uetr == null || !uetr.matches("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")) return "uetr must be a UUID v4";
        if (eventTime == null || completedAt == null) return "eventTime and completedAt are required";
        if (source == null || destination == null) return "source and destination are required";
        for (Party p : new Party[] {source, destination}) {
            if (p.currency() == null || p.amount() == null || p.pspId() == null) return "currency, amount and pspId are required";
        }
        if (exchangeRate == null || !exchangeRate.matches("\\d+\\.\\d{8}")) return "exchangeRate must have exactly 8 decimals";
        return null;
    }
}
