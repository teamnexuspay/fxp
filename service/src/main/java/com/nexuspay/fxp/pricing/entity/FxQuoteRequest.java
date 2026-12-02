package com.nexuspay.fxp.pricing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "fx_quote_request")
public class FxQuoteRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "quote_request_id", nullable = false, unique = true, length = 36)
    private String quoteRequestId;

    @Column(name = "requesting_psp_fin_inst_id", nullable = false, length = 35)
    private String requestingPspFinInstId;

    @Column(name = "source_country", nullable = false, length = 2)
    private String sourceCountry;

    @Column(name = "source_currency", nullable = false, length = 3)
    private String sourceCurrency;

    @Column(name = "destination_country", nullable = false, length = 2)
    private String destinationCountry;

    @Column(name = "destination_currency", nullable = false, length = 3)
    private String destinationCurrency;

    @Column(name = "amount_currency", nullable = false, length = 3)
    private String amountCurrency;

    @Column(name = "requested_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal requestedAmount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public FxQuoteRequest() {
    }

    public FxQuoteRequest(String quoteRequestId, String requestingPspFinInstId, String sourceCountry, String sourceCurrency,
                           String destinationCountry, String destinationCurrency, String amountCurrency,
                           BigDecimal requestedAmount, Instant createdAt) {
        this.quoteRequestId = quoteRequestId;
        this.requestingPspFinInstId = requestingPspFinInstId;
        this.sourceCountry = sourceCountry;
        this.sourceCurrency = sourceCurrency;
        this.destinationCountry = destinationCountry;
        this.destinationCurrency = destinationCurrency;
        this.amountCurrency = amountCurrency;
        this.requestedAmount = requestedAmount;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getQuoteRequestId() {
        return quoteRequestId;
    }

    public void setQuoteRequestId(String quoteRequestId) {
        this.quoteRequestId = quoteRequestId;
    }

    public String getRequestingPspFinInstId() {
        return requestingPspFinInstId;
    }

    public void setRequestingPspFinInstId(String requestingPspFinInstId) {
        this.requestingPspFinInstId = requestingPspFinInstId;
    }

    public String getSourceCountry() {
        return sourceCountry;
    }

    public void setSourceCountry(String sourceCountry) {
        this.sourceCountry = sourceCountry;
    }

    public String getSourceCurrency() {
        return sourceCurrency;
    }

    public void setSourceCurrency(String sourceCurrency) {
        this.sourceCurrency = sourceCurrency;
    }

    public String getDestinationCountry() {
        return destinationCountry;
    }

    public void setDestinationCountry(String destinationCountry) {
        this.destinationCountry = destinationCountry;
    }

    public String getDestinationCurrency() {
        return destinationCurrency;
    }

    public void setDestinationCurrency(String destinationCurrency) {
        this.destinationCurrency = destinationCurrency;
    }

    public String getAmountCurrency() {
        return amountCurrency;
    }

    public void setAmountCurrency(String amountCurrency) {
        this.amountCurrency = amountCurrency;
    }

    public BigDecimal getRequestedAmount() {
        return requestedAmount;
    }

    public void setRequestedAmount(BigDecimal requestedAmount) {
        this.requestedAmount = requestedAmount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
