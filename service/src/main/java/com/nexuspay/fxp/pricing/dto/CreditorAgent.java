package com.nexuspay.fxp.pricing.dto;

public record CreditorAgent(
    CreditorInterbankSettlementAmount interbankSettlementAmount,
    ChargesAmount chargesAmount,
    CreditorAccountAmount creditorAccountAmount
) {}
