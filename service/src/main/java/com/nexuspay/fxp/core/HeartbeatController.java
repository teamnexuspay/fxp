package com.nexuspay.fxp.core;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** {@code GET /v1/connectivity/heartbeat}: fxp is up (for NexusPay and the operators' checks). */
@RestController
public class HeartbeatController {

    private final String participant;
    private final Clock clock;

    public HeartbeatController(@Value("${fxp.provider-bic:ATLSGB2LXXX}") String participant) {
        this.participant = participant;
        this.clock = Clock.systemUTC();
    }

    @GetMapping("/v1/connectivity/heartbeat")
    public Map<String, String> heartbeat() {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("participant", participant);
        body.put("time", Instant.now(clock).truncatedTo(ChronoUnit.MILLIS).toString());
        return body;
    }
}
