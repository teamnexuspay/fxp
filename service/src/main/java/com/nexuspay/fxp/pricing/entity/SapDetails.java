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

@Entity
@Table(
    name = "sap_details",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"fxp_id", "source_country", "source_currency", "destination_country", "destination_currency"})
    }
)
public class SapDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fxp_id", nullable = false)
    private FxProvider fxProvider;

    @Column(name = "source_country", nullable = false, length = 2)
    private String sourceCountry;

    @Column(name = "source_currency", nullable = false, length = 3)
    private String sourceCurrency;

    @Column(name = "source_sap_bic", nullable = false, length = 35)
    private String sourceSapBic;

    @Column(name = "source_fxp_account", nullable = false, length = 35)
    private String sourceFxpAccount;

    @Column(name = "destination_country", nullable = false, length = 2)
    private String destinationCountry;

    @Column(name = "destination_currency", nullable = false, length = 3)
    private String destinationCurrency;

    @Column(name = "destination_sap_bic", nullable = false, length = 35)
    private String destinationSapBic;

    @Column(name = "destination_fxp_account", nullable = false, length = 35)
    private String destinationFxpAccount;

    public SapDetails() {
    }

    public SapDetails(FxProvider fxProvider, String sourceCountry, String sourceCurrency, String sourceSapBic, String sourceFxpAccount,
                      String destinationCountry, String destinationCurrency, String destinationSapBic, String destinationFxpAccount) {
        this.fxProvider = fxProvider;
        this.sourceCountry = sourceCountry;
        this.sourceCurrency = sourceCurrency;
        this.sourceSapBic = sourceSapBic;
        this.sourceFxpAccount = sourceFxpAccount;
        this.destinationCountry = destinationCountry;
        this.destinationCurrency = destinationCurrency;
        this.destinationSapBic = destinationSapBic;
        this.destinationFxpAccount = destinationFxpAccount;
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

    public String getSourceSapBic() {
        return sourceSapBic;
    }

    public void setSourceSapBic(String sourceSapBic) {
        this.sourceSapBic = sourceSapBic;
    }

    public String getSourceFxpAccount() {
        return sourceFxpAccount;
    }

    public void setSourceFxpAccount(String sourceFxpAccount) {
        this.sourceFxpAccount = sourceFxpAccount;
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

    public String getDestinationSapBic() {
        return destinationSapBic;
    }

    public void setDestinationSapBic(String destinationSapBic) {
        this.destinationSapBic = destinationSapBic;
    }

    public String getDestinationFxpAccount() {
        return destinationFxpAccount;
    }

    public void setDestinationFxpAccount(String destinationFxpAccount) {
        this.destinationFxpAccount = destinationFxpAccount;
    }
}
