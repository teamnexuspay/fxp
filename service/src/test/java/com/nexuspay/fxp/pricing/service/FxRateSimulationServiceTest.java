package com.nexuspay.fxp.pricing.service;

import java.math.BigDecimal;
import java.util.Random;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FxRateSimulationServiceTest {

    @Test
    void testRateFluctuationWithinBounds() {
        BigDecimal baseRate = new BigDecimal("1.37740000");
        BigDecimal maxFraction = new BigDecimal("0.0010"); // 0.10%

        FxRateSimulationService simulationService = new FxRateSimulationService(maxFraction, new Random());

        for (int i = 0; i < 100; i++) {
            BigDecimal simulatedRate = simulationService.simulateRate(baseRate);

            BigDecimal minExpected = baseRate.multiply(new BigDecimal("0.9990")).setScale(8, java.math.RoundingMode.HALF_UP);
            BigDecimal maxExpected = baseRate.multiply(new BigDecimal("1.0010")).setScale(8, java.math.RoundingMode.HALF_UP);

            assertTrue(
                simulatedRate.compareTo(minExpected) >= 0 && simulatedRate.compareTo(maxExpected) <= 0,
                "Simulated rate " + simulatedRate + " out of bounds [" + minExpected + ", " + maxExpected + "]"
            );
        }
    }

    @Test
    void testDeterministicSimulation() {
        BigDecimal baseRate = new BigDecimal("1.37740000");
        Random mockRandom = new Random() {
            @Override
            public double nextDouble() {
                return 1.0;
            }
        };

        FxRateSimulationService service = new FxRateSimulationService(new BigDecimal("0.0010"), mockRandom);
        BigDecimal rate = service.simulateRate(baseRate);

        assertEquals(new BigDecimal("1.37877740"), rate);
    }
}
