package com.nexuspay.fxp.pricing.publish;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nexuspay.fxp.core.ApiErrors;
import com.nexuspay.fxp.core.Mode;
import com.nexuspay.fxp.gatewayclient.NexusRateClient;
import com.nexuspay.fxp.pricing.service.FxRateSimulationService;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class RatePublishControllerTest {

    private static MockMvc mvc(String nexusUrl) {
        RateBook book = () -> List.of(new RateBook.Line("DE", "EUR", "SG", "SGD", "FXPEUR0001", "FXPSGD0001", new BigDecimal("1.3774")));
        RatePublisher p = new RatePublisher(book, new NexusRateClient(nexusUrl, Duration.ofSeconds(1)),
                new FxRateSimulationService(BigDecimal.ZERO, new Random(1)), Mode.DEMO);
        return MockMvcBuilders.standaloneSetup(new RatePublishController(p)).setControllerAdvice(new ApiErrors()).build();
    }

    @Test
    void testModeStubsEvenWithoutNexusPay() throws Exception {
        mvc("").perform(post("/api/rates/publish").header("X-Test-Mode", "true")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("STUBBED"))
                .andExpect(jsonPath("$[0].rate").value("1.37740000"));
    }

    @Test
    void demoOrLiveNeedNexusPay() throws Exception {
        mvc("").perform(post("/api/rates/publish").header("X-Demo-Mode", "true")).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.reasonCode").value("TE007"));
        mvc("").perform(post("/api/rates/publish")).andExpect(status().isServiceUnavailable());
    }

    @Test
    void bothHeadersAreRefused() throws Exception {
        mvc("").perform(post("/api/rates/publish").header("X-Test-Mode", "true").header("X-Demo-Mode", "true"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.reasonCode").value("TE001"));
    }
}
