package com.nexuspay.fxp.callback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * The verifier against a callback signed exactly as NexusPay signs it. The sample (body and headers) is the one in
 * openapi.yaml, produced by nexuspay-gateway's core.SignHMAC with key fxp-key-1 and secret s3cret.
 */
class CallbackVerifierTest {

    static final long CREATED = 1795858205L;
    static final String BODY = "{\"eventType\":\"PAYMENT_COMPLETED\",\"eventTime\":\"2026-11-28T09:30:05.000Z\",\"uetr\":\"3f2b1c9e-7a4d-4e8b-9c1a-5d6e7f8a9b0c\","
            + "\"completedAt\":\"2026-11-28T09:30:05.000Z\",\"source\":{\"currency\":\"EUR\",\"amount\":\"98.50\",\"pspId\":\"SRCPDEFFXXX\"},"
            + "\"destination\":{\"currency\":\"SGD\",\"amount\":\"135.67\",\"pspId\":\"DSTPSGSGXXX\"},\"exchangeRate\":\"1.37740000\","
            + "\"fxpRateId\":\"58497aec-d8c9-47d4-98ce-c26c3b1bc89e\"}";
    static final String INPUT = "sig1=(\"@method\" \"@authority\" \"@path\" \"@query\" \"content-type\" \"content-digest\");"
            + "created=1795858205;expires=1795858505;keyid=\"fxp-key-1\";alg=\"hmac-sha256\";tag=\"nexus-v1\"";
    static final String SIGNATURE = "sig1=:B1lUy7tOnM+lgtD3Y6JiC1q1KydPRw6MxCgLwX9Resw=:";

    static CallbackVerifier verifier(long now) {
        return new CallbackVerifier("fxp-key-1", "s3cret", Clock.fixed(Instant.ofEpochSecond(now), ZoneOffset.UTC));
    }

    static String digest(String body) throws Exception {
        byte[] d = java.security.MessageDigest.getInstance("SHA-512").digest(body.getBytes(StandardCharsets.UTF_8));
        return "sha-512=:" + java.util.Base64.getEncoder().encodeToString(d) + ":";
    }

    static CallbackVerifier.Request request(String body, String digest, String input, String signature) {
        return new CallbackVerifier.Request("POST", "localhost:8083", "/v1/nexus/payment-notifications", null,
                "application/json", digest, input, signature, body.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void nexusPaySignatureVerifies() throws Exception {
        assertEquals(Optional.empty(), verifier(CREATED + 10).problem(request(BODY, digest(BODY), INPUT, SIGNATURE)));
    }

    @Test
    void changedBodyFailsTheDigest() throws Exception {
        String other = BODY.replace("135.67", "999.99");
        assertEquals(Optional.of("Content-Digest does not match the body"),
                verifier(CREATED).problem(request(other, digest(BODY), INPUT, SIGNATURE)));
    }

    @Test
    void changedBodyWithNewDigestFailsTheSignature() throws Exception {
        String other = BODY.replace("135.67", "999.99");
        assertEquals(Optional.of("signature does not verify"), verifier(CREATED).problem(request(other, digest(other), INPUT, SIGNATURE)));
    }

    @Test
    void wrongSecretOrAuthorityFails() throws Exception {
        CallbackVerifier wrong = new CallbackVerifier("fxp-key-1", "other", Clock.fixed(Instant.ofEpochSecond(CREATED), ZoneOffset.UTC));
        assertEquals(Optional.of("signature does not verify"), wrong.problem(request(BODY, digest(BODY), INPUT, SIGNATURE)));
        CallbackVerifier.Request otherHost = new CallbackVerifier.Request("POST", "fxp.example:8083", "/v1/nexus/payment-notifications", null,
                "application/json", digest(BODY), INPUT, SIGNATURE, BODY.getBytes(StandardCharsets.UTF_8));
        assertEquals(Optional.of("signature does not verify"), verifier(CREATED).problem(otherHost));
    }

    @Test
    void expiredSignatureFails() throws Exception {
        assertEquals(Optional.of("signature expired"), verifier(CREATED + 301).problem(request(BODY, digest(BODY), INPUT, SIGNATURE)));
    }

    @Test
    void unknownKeyOrMissingHeadersFail() throws Exception {
        assertEquals(Optional.of("unknown keyid, alg or tag"),
                verifier(CREATED).problem(request(BODY, digest(BODY), INPUT.replace("fxp-key-1", "fxp-key-2"), SIGNATURE)));
        assertEquals(Optional.of("Content-Digest, Signature-Input and Signature are required"),
                verifier(CREATED).problem(request(BODY, digest(BODY), INPUT, null)));
        assertTrue(verifier(CREATED).problem(request(BODY, digest(BODY), "sig1=(\"@method\");created=1", SIGNATURE)).isPresent());
    }

    @Test
    void withoutASecretNothingVerifies() throws Exception {
        CallbackVerifier none = new CallbackVerifier("fxp-key-1", "", Clock.systemUTC());
        assertTrue(none.problem(request(BODY, digest(BODY), INPUT, SIGNATURE)).orElseThrow().startsWith("no callback secret"));
    }
}
