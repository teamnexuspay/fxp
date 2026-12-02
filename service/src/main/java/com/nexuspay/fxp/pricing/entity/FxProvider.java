package com.nexuspay.fxp.pricing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "fx_provider")
public class FxProvider {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "provider_name", nullable = false, length = 100)
    private String providerName;

    @Column(name = "fin_inst_id_type", nullable = false, length = 20)
    private String finInstIdType;

    @Column(name = "fin_inst_id", nullable = false, unique = true, length = 35)
    private String finInstId;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    public FxProvider() {
    }

    public FxProvider(String providerName, String finInstIdType, String finInstId, boolean active) {
        this.providerName = providerName;
        this.finInstIdType = finInstIdType;
        this.finInstId = finInstId;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getProviderName() {
        return providerName;
    }

    public void setProviderName(String providerName) {
        this.providerName = providerName;
    }

    public String getFinInstIdType() {
        return finInstIdType;
    }

    public void setFinInstIdType(String finInstIdType) {
        this.finInstIdType = finInstIdType;
    }

    public String getFinInstId() {
        return finInstId;
    }

    public void setFinInstId(String finInstId) {
        this.finInstId = finInstId;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
