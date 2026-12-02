package com.nexuspay.fxp.pricing.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Random;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class FxRateSimulationService {

    private final BigDecimal maxFluctuationFraction;
    private final Random random;

    @Autowired
    public FxRateSimulationService(
        @Value("${pricing.max-fluctuation-percentage:0.0010}") BigDecimal maxFluctuationFraction
    ) {
        this(maxFluctuationFraction, new Random());
    }

    public FxRateSimulationService(BigDecimal maxFluctuationFraction, Random random) {
        this.maxFluctuationFraction = maxFluctuationFraction;
        this.random = random;
    }

    public BigDecimal simulateRate(BigDecimal baseRate) {
        if (baseRate == null) {
            throw new IllegalArgumentException("Base rate must not be null");
        }
        // Random value between -1.0 and +1.0
        double randomFactor = (random.nextDouble() * 2.0) - 1.0;
        // Convert to fluctuation between -maxFluctuationFraction and +maxFluctuationFraction
        BigDecimal fluctuation = maxFluctuationFraction.multiply(BigDecimal.valueOf(randomFactor));
        BigDecimal multiplier = BigDecimal.ONE.add(fluctuation);
        return baseRate.multiply(multiplier).setScale(8, RoundingMode.HALF_UP);
    }
}
