package com.nexuspay.fxp.core;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class HeartbeatControllerTest {

    @Test
    void saysUpWithTheProviderBic() throws Exception {
        MockMvcBuilders.standaloneSetup(new HeartbeatController("ATLSGB2LXXX")).build()
                .perform(get("/v1/connectivity/heartbeat")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.participant").value("ATLSGB2LXXX"))
                .andExpect(jsonPath("$.time").exists());
    }
}
