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
    name = "psp_relationship",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"psp_fin_inst_id_type", "psp_fin_inst_id", "fxp_id"})
    }
)
public class PspRelationship {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "psp_fin_inst_id_type", nullable = false, length = 20)
    private String pspFinInstIdType;

    @Column(name = "psp_fin_inst_id", nullable = false, length = 35)
    private String pspFinInstId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "fxp_id", nullable = false)
    private FxProvider fxProvider;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    public PspRelationship() {
    }

    public PspRelationship(String pspFinInstIdType, String pspFinInstId, FxProvider fxProvider, boolean active) {
        this.pspFinInstIdType = pspFinInstIdType;
        this.pspFinInstId = pspFinInstId;
        this.fxProvider = fxProvider;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPspFinInstIdType() {
        return pspFinInstIdType;
    }

    public void setPspFinInstIdType(String pspFinInstIdType) {
        this.pspFinInstIdType = pspFinInstIdType;
    }

    public String getPspFinInstId() {
        return pspFinInstId;
    }

    public void setPspFinInstId(String pspFinInstId) {
        this.pspFinInstId = pspFinInstId;
    }

    public FxProvider getFxProvider() {
        return fxProvider;
    }

    public void setFxProvider(FxProvider fxProvider) {
        this.fxProvider = fxProvider;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
