package com.nexuspay.fxp.pricing.service;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QuoteCalculationServiceTest {

    private QuoteCalculationService calculationService;

    @BeforeEach
    void setUp() {
        calculationService = new QuoteCalculationService();
    }

    @Test
    void testSourceAmountFixedCalculation() {
        QuoteCalculationResult result = calculationService.calculateAmounts(
            "EUR", "SGD", "EUR",
            new BigDecimal("98.50"),
            new BigDecimal("1.37740000"),
            new BigDecimal("0.67")
        );

        assertEquals(new BigDecimal("98.50"), result.sourceAmount());
        assertEquals(new BigDecimal("135.67"), result.destinationInterbankAmount());
        assertEquals(new BigDecimal("0.67"), result.destinationPspFee());
        assertEquals(new BigDecimal("135.00"), result.beneficiaryAmount());
    }

    @Test
    void testDestinationAmountFixedCalculation() {
        QuoteCalculationResult result = calculationService.calculateAmounts(
            "EUR", "SGD", "SGD",
            new BigDecimal("135.00"),
            new BigDecimal("1.37740000"),
            new BigDecimal("0.67")
        );

        assertEquals(new BigDecimal("135.00"), result.beneficiaryAmount());
        assertEquals(new BigDecimal("135.67"), result.destinationInterbankAmount());
        assertEquals(new BigDecimal("0.67"), result.destinationPspFee());
        assertEquals(new BigDecimal("98.50"), result.sourceAmount());
    }

    @Test
    void testInvalidAmountCurrency() {
        assertThrows(IllegalArgumentException.class, () ->
            calculationService.calculateAmounts(
                "EUR", "SGD", "USD",
                new BigDecimal("100.00"),
                new BigDecimal("1.37740000"),
                new BigDecimal("0.67")
            )
        );
    }
}
