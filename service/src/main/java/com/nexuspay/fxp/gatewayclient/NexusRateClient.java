package com.nexuspay.fxp.gatewayclient;

import com.nexuspay.fxp.core.Mode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Calls NexusPay's FXP API: {@code POST /v1/rates} (spec 11.10). Plain HTTP for the prototype; a real hub identifies
 * the FXP by its client certificate, so pointing this at one needs mTLS (an SSL bundle on the HttpClient).
 */
@Component
public class NexusRateClient {

    /** What NexusPay answered. */
    public record Answer(int status, String body) {
        public boolean ok() { return status / 100 == 2; }
    }

    private final String baseUrl;
    private final Duration timeout;
    private final HttpClient http;

    public NexusRateClient(@Value("${fxp.nexus.url:}") String baseUrl, @Value("${fxp.nexus.timeout:PT5S}") Duration timeout) {
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
        this.timeout = timeout;
        this.http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(timeout).build();
    }

    public boolean configured() {
        return !baseUrl.isEmpty();
    }

    /** Posts one rate (JSON); DEMO calls carry {@code X-Demo-Mode: true}. Never called in MOCK mode. */
    public Answer postRate(String json, Mode mode) {
        if (mode == Mode.MOCK) {
            throw new IllegalStateException("mock mode never calls NexusPay");
        }
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(baseUrl + "/v1/rates")).timeout(timeout)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8));
        if (mode == Mode.DEMO) {
            b.header(Mode.DEMO_HEADER, "true");
        }
        try {
            HttpResponse<String> r = http.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new Answer(r.statusCode(), r.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Answer(0, "interrupted");
        } catch (Exception e) {
            return new Answer(0, e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
}
