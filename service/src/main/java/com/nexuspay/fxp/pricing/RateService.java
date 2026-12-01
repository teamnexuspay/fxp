package com.nexuspay.fxp.pricing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class RateService {

    private final ObjectMapper objectMapper;

    private JsonNode rateData;
    private Instant startTime;

    public RateService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void loadRates() throws Exception {
        rateData = objectMapper.readTree(
                new ClassPathResource(
                        "mock-data/rates.json"
                ).getInputStream()
        );

        startTime = Instant.now();
    }

    public List<FxRate> getRates(
            String sourceCurrency,
            String destinationCurrency,
            String provider
    ) {

        long currentMinute = getCurrentMinute();

        if (currentMinute >= minuteSnapshots.size()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "RATE_DATA_EXPIRED"
            );
        }

        JsonNode snapshot = minuteSnapshots.get((int) currentMinute);

        List<FxRate> matchingRates = new ArrayList<>();

        for (JsonNode rateNode : snapshot.path("rates")) {

            String source = rateNode.path("sourceCurrency").asText();
            String destination = rateNode.path("destinationCurrency").asText();
            String providerCode = rateNode.path("providerCode").asText();

            boolean corridorMatches =
                    source.equalsIgnoreCase(sourceCurrency)
                            && destination.equalsIgnoreCase(destinationCurrency);

            boolean providerMatches =
                    provider == null
                            || providerCode.equalsIgnoreCase(provider);

            if (corridorMatches && providerMatches) {

                matchingRates.add(new FxRate(
                        source,
                        destination,
                        rateNode.path("rateId").asText(),
                        providerCode,
                        rateNode.decimalValue("exchangeRate")
                ));
            }
        }

        return matchingRates;
    }
}