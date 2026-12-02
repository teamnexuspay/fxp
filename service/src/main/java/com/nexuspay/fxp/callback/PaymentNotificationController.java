package com.nexuspay.fxp.callback;

import com.nexuspay.fxp.core.ApiException;
import com.nexuspay.fxp.core.Mode;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * The FXP Callback API (spec 11.11): NexusPay tells the FXP that a payment using its rate completed. The raw body is
 * verified before it is read; 4xx answers are final for NexusPay (it does not retry them), so they are only for bad
 * requests, never for our own trouble.
 */
@RestController
public class PaymentNotificationController {

    private static final Logger log = LoggerFactory.getLogger(PaymentNotificationController.class);

    private final CallbackVerifier verifier;
    private final PaymentNotificationStore store;
    private final JsonMapper json;

    public PaymentNotificationController(CallbackVerifier verifier, PaymentNotificationStore store) {
        this.verifier = verifier;
        this.store = store;
        // Strict: an unknown field means the body is not NexusPay's (spec 11.11 allows no extra fields).
        this.json = JsonMapper.builder().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();
    }

    @PostMapping(path = "/v1/nexus/payment-notifications")
    public ResponseEntity<Void> paymentCompleted(HttpServletRequest http, @RequestBody byte[] body,
            @RequestHeader(value = "Content-Digest", required = false) String digest,
            @RequestHeader(value = "Signature-Input", required = false) String input,
            @RequestHeader(value = "Signature", required = false) String signature,
            @RequestHeader(value = Mode.TEST_HEADER, required = false) String test,
            @RequestHeader(value = Mode.DEMO_HEADER, required = false) String demo) {
        Mode mode = Mode.of(test, demo);
        if (mode == Mode.MOCK) {
            throw new ApiException(400, "TE004", "MOCK_NOT_ALLOWED", "X-Test-Mode requests are stubbed by the caller and must not be sent here");
        }
        String authority = http.getHeader("Host") != null ? http.getHeader("Host") : http.getServerName() + ":" + http.getServerPort();
        CallbackVerifier.Request r = new CallbackVerifier.Request(http.getMethod(), authority, http.getRequestURI(),
                http.getQueryString(), http.getHeader("Content-Type"), digest, input, signature, body);
        verifier.problem(r).ifPresent(p -> {
            throw new ApiException(401, "TE003", "INVALID_SIGNATURE", p);
        });
        PaymentCompleted n;
        try {
            n = json.readValue(body, PaymentCompleted.class);
        } catch (JacksonException e) {
            throw new ApiException(400, "TE001", "INVALID_REQUEST", "not a PaymentCompleted: " + e.getOriginalMessage());
        }
        String problem = n.problem();
        if (problem != null) {
            throw new ApiException(400, "TE001", "INVALID_REQUEST", problem);
        }
        if (store.add(n, mode == Mode.DEMO, Instant.now())) {
            log.info("Payment completed using our rate: {} {} -> {} {}", n.source().currency(), n.source().amount(),
                    n.destination().currency(), n.destination().amount());
        }
        return ResponseEntity.noContent().build();
    }

    /** What has been received (for the FXP's reconciliation and the demo). */
    @GetMapping("/api/payment-notifications")
    public List<PaymentNotificationStore.Received> received() {
        return store.all();
    }
}
