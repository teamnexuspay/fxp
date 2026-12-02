package com.nexuspay.fxp.pricing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;

@Entity
@Table(
    name = "psp_fee",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"fxp_id", "destination_country", "destination_currency"})
    }
)
public class PspFee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fxp_id", nullable = false)
    private FxProvider fxProvider;

    @Column(name = "destination_country", nullable = false, length = 2)
    private String destinationCountry;

    @Column(name = "destination_currency", nullable = false, length = 3)
    private String destinationCurrency;

    @Column(name = "fee_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal feeAmount;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    public PspFee() {
    }

    public PspFee(FxProvider fxProvider, String destinationCountry, String destinationCurrency, BigDecimal feeAmount, boolean active) {
        this.fxProvider = fxProvider;
        this.destinationCountry = destinationCountry;
        this.destinationCurrency = destinationCurrency;
        this.feeAmount = feeAmount;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public FxProvider getFxProvider() {
        return fxProvider;
    }

    public void setFxProvider(FxProvider fxProvider) {
        this.fxProvider = fxProvider;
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

    public BigDecimal getFeeAmount() {
        return feeAmount;
    }

    public void setFeeAmount(BigDecimal feeAmount) {
        this.feeAmount = feeAmount;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
