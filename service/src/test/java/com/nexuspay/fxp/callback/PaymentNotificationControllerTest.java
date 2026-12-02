package com.nexuspay.fxp.callback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nexuspay.fxp.core.ApiErrors;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class PaymentNotificationControllerTest {

    private static final String PATH = "/v1/nexus/payment-notifications";
    private static final long NOW = Instant.now().getEpochSecond();

    private PaymentNotificationStore store;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        store = new PaymentNotificationStore();
        CallbackVerifier verifier = new CallbackVerifier("fxp-key-1", "s3cret", Clock.fixed(Instant.ofEpochSecond(NOW), ZoneOffset.UTC));
        mvc = MockMvcBuilders.standaloneSetup(new PaymentNotificationController(verifier, store))
                .setControllerAdvice(new ApiErrors()).build();
    }

    /** Signs a body as NexusPay does (core.SignHMAC), for host localhost:8083. */
    static MockHttpServletRequestBuilder signed(String body, String secret) throws Exception {
        String digest = CallbackVerifierTest.digest(body);
        String params = "(\"@method\" \"@authority\" \"@path\" \"@query\" \"content-type\" \"content-digest\");created=" + NOW
                + ";expires=" + (NOW + 300) + ";keyid=\"fxp-key-1\";alg=\"hmac-sha256\";tag=\"nexus-v1\"";
        String base = CallbackVerifier.signatureBase(new CallbackVerifier.Request("POST", "localhost:8083", PATH, null,
                "application/json", digest, null, null, null), digest, params);
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String sig = "sig1=:" + Base64.getEncoder().encodeToString(mac.doFinal(base.getBytes(StandardCharsets.UTF_8))) + ":";
        return post(PATH).header("Host", "localhost:8083").contentType(MediaType.APPLICATION_JSON).content(body)
                .header("Content-Digest", digest).header("Signature-Input", "sig1=" + params).header("Signature", sig);
    }

    @Test
    void genuineNotificationIsStoredOnce() throws Exception {
        mvc.perform(signed(CallbackVerifierTest.BODY, "s3cret")).andExpect(status().isNoContent());
        mvc.perform(signed(CallbackVerifierTest.BODY, "s3cret")).andExpect(status().isNoContent());
        assertEquals(1, store.all().size());
        PaymentCompleted n = store.all().getFirst().notification();
        assertEquals("135.67", n.destination().amount());
        assertEquals("SRCPDEFFXXX", n.source().pspId());
        mvc.perform(get("/api/payment-notifications")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].notification.uetr").value("3f2b1c9e-7a4d-4e8b-9c1a-5d6e7f8a9b0c"));
    }

    @Test
    void demoNotificationIsMarked() throws Exception {
        mvc.perform(signed(CallbackVerifierTest.BODY, "s3cret").header("X-Demo-Mode", "true")).andExpect(status().isNoContent());
        assertTrue(store.all().getFirst().demo());
    }

    @Test
    void forgedNotificationIsRefused() throws Exception {
        mvc.perform(signed(CallbackVerifierTest.BODY, "guess")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.reasonCode").value("TE003"));
        assertTrue(store.all().isEmpty());
    }

    @Test
    void unsignedNotificationIsRefused() throws Exception {
        mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(CallbackVerifierTest.BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void mockModeIsRefused() throws Exception {
        mvc.perform(signed(CallbackVerifierTest.BODY, "s3cret").header("X-Test-Mode", "true")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.reasonCode").value("TE004"));
    }

    @Test
    void extraFieldsOrBadValuesAreRefused() throws Exception {
        String extra = CallbackVerifierTest.BODY.replace("\"exchangeRate\"", "\"fee\":\"1.00\",\"exchangeRate\"");
        mvc.perform(signed(extra, "s3cret")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.reasonCode").value("TE001"));
        String badRate = CallbackVerifierTest.BODY.replace("1.37740000", "1.3774");
        mvc.perform(signed(badRate, "s3cret")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.description").value("exchangeRate must have exactly 8 decimals"));
        assertTrue(store.all().isEmpty());
    }
}
