package com.nexuspay.fxp.pricing.publish;

import com.nexuspay.fxp.core.Mode;
import com.nexuspay.fxp.gatewayclient.NexusRateClient;
import com.nexuspay.fxp.pricing.service.FxRateSimulationService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Publishes this FXP's rates to NexusPay ({@code POST /v1/rates}, spec 11.10): NexusPay turns them into quotes for
 * Source PSPs. Each publish takes the base rate, moves it by the simulated market fluctuation and rounds it to exactly
 * 8 decimals, as NexusPay requires.
 *
 * <p>In MOCK mode nothing is sent: the result is what NexusPay would answer (status {@code STUBBED}). On a schedule
 * ({@code fxp.rates.publish-interval}) it publishes in {@code fxp.nexus.scheduled-mode} (DEMO or LIVE), only when
 * {@code fxp.nexus.url} is set.
 */
@Service
public class RatePublisher {

    private static final Logger log = LoggerFactory.getLogger(RatePublisher.class);

    /** The outcome for one corridor. {@code status}: PUBLISHED, STUBBED or FAILED. */
    public record Result(String corridor, String rate, String status, int httpStatus, String nexusAnswer) { }

    private final RateBook book;
    private final NexusRateClient nexus;
    private final FxRateSimulationService simulation;
    private final Mode scheduledMode;

    public RatePublisher(RateBook book, NexusRateClient nexus, FxRateSimulationService simulation,
                         @Value("${fxp.nexus.scheduled-mode:DEMO}") Mode scheduledMode) {
        this.book = book;
        this.nexus = nexus;
        this.simulation = simulation;
        if (scheduledMode == Mode.MOCK) {
            throw new IllegalArgumentException("fxp.nexus.scheduled-mode must be DEMO or LIVE");
        }
        this.scheduledMode = scheduledMode;
    }

    public boolean connected() {
        return nexus.configured();
    }

    public List<Result> publish(Mode mode) {
        List<Result> out = new ArrayList<>();
        for (RateBook.Line line : book.lines()) {
            String rate = simulation.simulateRate(line.baseRate()).setScale(8, RoundingMode.HALF_UP).toPlainString();
            String json = rateJson(line, rate);
            if (mode == Mode.MOCK) {
                out.add(new Result(line.corridor(), rate, "STUBBED", 200, stubAnswer(line, rate)));
                continue;
            }
            NexusRateClient.Answer a = nexus.postRate(json, mode);
            out.add(new Result(line.corridor(), rate, a.ok() ? "PUBLISHED" : "FAILED", a.status(), a.body()));
            if (!a.ok()) {
                // Spec 11.10: a refused update leaves the last valid rate live on NexusPay.
                log.warn("NexusPay refused the rate for {}: {}", line.corridor(), a.status());
            }
        }
        return out;
    }

    @Scheduled(initialDelayString = "${fxp.rates.publish-initial-delay:PT10S}", fixedDelayString = "${fxp.rates.publish-interval:PT1M}")
    public void publishOnSchedule() {
        if (!nexus.configured()) {
            return;
        }
        List<Result> results = publish(scheduledMode);
        long failed = results.stream().filter(r -> r.status().equals("FAILED")).count();
        log.info("Published {} rates to NexusPay ({} mode), {} refused", results.size() - failed, scheduledMode, failed);
    }

    /** The body NexusPay expects: the corridor and the rate (the hub finds the FXP's SAP accounts itself). */
    static String rateJson(RateBook.Line l, String rate) {
        return "{\"sourceCountry\":\"" + l.sourceCountry() + "\",\"sourceCurrency\":\"" + l.sourceCurrency()
                + "\",\"destinationCountry\":\"" + l.destinationCountry() + "\",\"destinationCurrency\":\"" + l.destinationCurrency()
                + "\",\"rate\":\"" + rate + "\"}";
    }

    /** Shaped like NexusPay's answer to POST /v1/rates (see nexuspay-fxp-api.yaml). */
    private static String stubAnswer(RateBook.Line l, String rate) {
        return "{\"id\":\"" + UUID.randomUUID() + "\",\"sourceCountry\":\"" + l.sourceCountry() + "\",\"sourceCurrency\":\""
                + l.sourceCurrency() + "\",\"destinationCountry\":\"" + l.destinationCountry() + "\",\"destinationCurrency\":\""
                + l.destinationCurrency() + "\",\"rate\":\"" + rate + "\",\"isExpired\":false}";
    }

    /** For tests and checks: a rate is publishable only with exactly 8 decimals. */
    static boolean eightDecimals(String rate) {
        return new BigDecimal(rate).scale() == 8;
    }
}
