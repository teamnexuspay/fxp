package com.nexuspay.fxp.pricing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "fx_quote")
public class FxQuote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "quote_id", nullable = false, unique = true, length = 36)
    private String quoteId;

    @Column(name = "quote_request_id", nullable = false, length = 36)
    private String quoteRequestId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fxp_id", nullable = false)
    private FxProvider fxProvider;

    @Column(name = "exchange_rate", nullable = false, precision = 19, scale = 8)
    private BigDecimal exchangeRate;

    @Column(name = "source_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal sourceAmount;

    @Column(name = "destination_interbank_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal destinationInterbankAmount;

    @Column(name = "destination_psp_fee", nullable = false, precision = 19, scale = 4)
    private BigDecimal destinationPspFee;

    @Column(name = "beneficiary_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal beneficiaryAmount;

    @Column(name = "issued_date_time", nullable = false)
    private Instant issuedDateTime;

    @Column(name = "expiry_date_time", nullable = false)
    private Instant expiryDateTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private QuoteStatus status = QuoteStatus.ACTIVE;

    public FxQuote() {
    }

    public FxQuote(String quoteId, String quoteRequestId, FxProvider fxProvider, BigDecimal exchangeRate,
                   BigDecimal sourceAmount, BigDecimal destinationInterbankAmount, BigDecimal destinationPspFee,
                   BigDecimal beneficiaryAmount, Instant issuedDateTime, Instant expiryDateTime, QuoteStatus status) {
        this.quoteId = quoteId;
        this.quoteRequestId = quoteRequestId;
        this.fxProvider = fxProvider;
        this.exchangeRate = exchangeRate;
        this.sourceAmount = sourceAmount;
        this.destinationInterbankAmount = destinationInterbankAmount;
        this.destinationPspFee = destinationPspFee;
        this.beneficiaryAmount = beneficiaryAmount;
        this.issuedDateTime = issuedDateTime;
        this.expiryDateTime = expiryDateTime;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getQuoteId() {
        return quoteId;
    }

    public void setQuoteId(String quoteId) {
        this.quoteId = quoteId;
    }

    public String getQuoteRequestId() {
        return quoteRequestId;
    }

    public void setQuoteRequestId(String quoteRequestId) {
        this.quoteRequestId = quoteRequestId;
    }

    public FxProvider getFxProvider() {
        return fxProvider;
    }

    public void setFxProvider(FxProvider fxProvider) {
        this.fxProvider = fxProvider;
    }

    public BigDecimal getExchangeRate() {
        return exchangeRate;
    }

    public void setExchangeRate(BigDecimal exchangeRate) {
        this.exchangeRate = exchangeRate;
    }

    public BigDecimal getSourceAmount() {
        return sourceAmount;
    }

    public void setSourceAmount(BigDecimal sourceAmount) {
        this.sourceAmount = sourceAmount;
    }

    public BigDecimal getDestinationInterbankAmount() {
        return destinationInterbankAmount;
    }

    public void setDestinationInterbankAmount(BigDecimal destinationInterbankAmount) {
        this.destinationInterbankAmount = destinationInterbankAmount;
    }

    public BigDecimal getDestinationPspFee() {
        return destinationPspFee;
    }

    public void setDestinationPspFee(BigDecimal destinationPspFee) {
        this.destinationPspFee = destinationPspFee;
    }

    public BigDecimal getBeneficiaryAmount() {
        return beneficiaryAmount;
    }

    public void setBeneficiaryAmount(BigDecimal beneficiaryAmount) {
        this.beneficiaryAmount = beneficiaryAmount;
    }

    public Instant getIssuedDateTime() {
        return issuedDateTime;
    }

    public void setIssuedDateTime(Instant issuedDateTime) {
        this.issuedDateTime = issuedDateTime;
    }

    public Instant getExpiryDateTime() {
        return expiryDateTime;
    }

    public void setExpiryDateTime(Instant expiryDateTime) {
        this.expiryDateTime = expiryDateTime;
    }

    public QuoteStatus getStatus() {
        return status;
    }

    public void setStatus(QuoteStatus status) {
        this.status = status;
    }
}
