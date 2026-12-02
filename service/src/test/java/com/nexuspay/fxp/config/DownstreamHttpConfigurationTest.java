package com.nexuspay.fxp.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.profiles.active=test")
class DownstreamHttpConfigurationTest {

    @Autowired
    @Qualifier("downstreamRestClientBuilder")
    private RestClient.Builder restClientBuilder;

    @Test
    void mockProfileMarksDownstreamCallsAndUsesStubbedResponse() {
        restClientBuilder.baseUrl("http://mock-downstream.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
        server.expect(requestTo("http://mock-downstream.test/next"))
                .andExpect(header("X-Test-Mode", "true"))
                .andRespond(withSuccess("stubbed", MediaType.TEXT_PLAIN));

        String response = restClientBuilder.build()
                .get()
                .uri("/next")
                .retrieve()
                .body(String.class);

        assertEquals("stubbed", response);
        server.verify();
    }

    @Test
    void demoModeCustomizerMarksCallsAndProductionCustomizerAddsNoHeader() {
        assertModeHeader("X-Demo-Mode", "true");
        assertModeHeader("", null);
    }

    private static void assertModeHeader(String modeHeader, String expectedValue) {
        RestClient.Builder builder = new DownstreamHttpConfiguration()
                .downstreamRestClientBuilder(modeHeader)
                .baseUrl("http://mode.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        var request = server.expect(requestTo("http://mode.test/next"));
        if (expectedValue == null) {
            request.andExpect(actual -> {
                assertNull(actual.getHeaders().getFirst("X-Test-Mode"));
                assertNull(actual.getHeaders().getFirst("X-Demo-Mode"));
            });
        } else {
            request.andExpect(header(modeHeader, expectedValue));
        }
        request.andRespond(withSuccess("ok", MediaType.TEXT_PLAIN));

        builder.build().get().uri("/next").retrieve().toBodilessEntity();
        server.verify();
    }
}
