package com.nexuspay.fxp.pricing.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;

@Service
public class QuoteCalculationService {

    public QuoteCalculationResult calculateAmounts(
        String sourceCurrency,
        String destinationCurrency,
        String amountCurrency,
        BigDecimal requestedAmount,
        BigDecimal simulatedRate,
        BigDecimal destinationPspFee
    ) {
        if (requestedAmount == null || requestedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Requested amount must be greater than zero");
        }
        if (simulatedRate == null || simulatedRate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Simulated exchange rate must be greater than zero");
        }
        if (destinationPspFee == null || destinationPspFee.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Destination PSP fee must not be negative");
        }

        BigDecimal sourceAmount;
        BigDecimal destinationInterbankAmount;
        BigDecimal beneficiaryAmount;

        if (amountCurrency.equalsIgnoreCase(sourceCurrency)) {
            // Scenario A: Source amount fixed
            sourceAmount = requestedAmount.setScale(2, RoundingMode.HALF_UP);
            destinationInterbankAmount = sourceAmount.multiply(simulatedRate).setScale(2, RoundingMode.HALF_UP);
            beneficiaryAmount = destinationInterbankAmount.subtract(destinationPspFee).setScale(2, RoundingMode.HALF_UP);
        } else if (amountCurrency.equalsIgnoreCase(destinationCurrency)) {
            // Scenario B: Destination amount fixed
            beneficiaryAmount = requestedAmount.setScale(2, RoundingMode.HALF_UP);
            destinationInterbankAmount = beneficiaryAmount.add(destinationPspFee).setScale(2, RoundingMode.HALF_UP);
            sourceAmount = destinationInterbankAmount.divide(simulatedRate, 2, RoundingMode.HALF_UP);
        } else {
            throw new IllegalArgumentException("amountCurrency must be either sourceCurrency or destinationCurrency");
        }

        return new QuoteCalculationResult(
            sourceAmount,
            destinationInterbankAmount,
            destinationPspFee,
            beneficiaryAmount
        );
    }
}
