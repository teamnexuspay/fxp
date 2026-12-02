package com.nexuspay.fxp.pricing.publish;

import com.nexuspay.fxp.core.ApiException;
import com.nexuspay.fxp.core.Mode;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Publish the rate book now, in the caller's mode ({@code X-Test-Mode} stubs NexusPay, {@code X-Demo-Mode} marks the calls). */
@RestController
@RequestMapping("/api/rates")
public class RatePublishController {

    private final RatePublisher publisher;

    public RatePublishController(RatePublisher publisher) {
        this.publisher = publisher;
    }

    @PostMapping("/publish")
    public List<RatePublisher.Result> publish(@RequestHeader(value = Mode.TEST_HEADER, required = false) String test,
                                              @RequestHeader(value = Mode.DEMO_HEADER, required = false) String demo) {
        Mode mode = Mode.of(test, demo);
        if (mode != Mode.MOCK && !publisher.connected()) {
            throw new ApiException(503, "TE007", "NOT_CONNECTED", "fxp.nexus.url is not set; use X-Test-Mode: true to stub NexusPay");
        }
        return publisher.publish(mode);
    }
}
