package com.nexuspay.fxp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

/**
 * Keeps the two Swagger files honest: they parse and cover the flows, fxp does not claim NexusPay's quotes API, and the
 * callback sample's RFC 9421 headers verify the way spec 11.11 tells an FXP to verify them (the same bytes NexusPay's
 * {@code core.SignHMAC} produces).
 */
class OpenApiContractTest {

    private static final String CALLBACK = "/v1/nexus/payment-notifications";

    @SuppressWarnings("unchecked")
    private static Map<String, Object> load(String name) throws IOException {
        try (InputStream in = OpenApiContractTest.class.getResourceAsStream("/static/" + name)) {
            return new Yaml().load(in);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object o, String... keys) {
        Object n = o;
        for (String k : keys) {
            n = ((Map<String, Object>) n).get(k);
        }
        return (Map<String, Object>) n;
    }

    @Test
    void hostedContractCoversTheCallbackAndNotQuotes() throws IOException {
        Map<String, Object> doc = load("openapi.yaml");
        assertEquals("3.1.0", doc.get("openapi"));
        Map<String, Object> paths = map(doc, "paths");
        for (String p : List.of(CALLBACK, "/api/payment-notifications", "/api/rates/publish", "/v1/connectivity/heartbeat")) {
            assertTrue(paths.containsKey(p), p);
        }
        assertFalse(paths.containsKey("/v1/quotes"), "the quotes stand-in is not fxp's contract: quotes are NexusPay's");
    }

    @Test
    void calledContractCoversTheHubFxpApi() throws IOException {
        Map<String, Object> paths = map(load("nexuspay-fxp-api.yaml"), "paths");
        for (String p : List.of("/v1/rates", "/v1/rates/count", "/v1/rates/{id}", "/v1/tiers", "/v1/tiers/{id}",
                "/v1/relationships/fxps/{fxpId}/psps", "/v1/relationships/fxps/{fxpId}/psps/{pspId}",
                "/v1/fxp-transaction-summary", "/v1/fxp-transaction-report", "/v1/fxp-track-and-trace/{uetr}")) {
            assertTrue(paths.containsKey(p), p);
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void callbackSampleSignatureVerifies() throws IOException, GeneralSecurityException {
        Map<String, Object> op = map(load("openapi.yaml"), "paths", CALLBACK, "post");
        Map<String, Object> ex = (Map<String, Object>) op.get("x-signature-example");
        String body = (String) ex.get("rawBody");
        String authority = (String) ex.get("authority");
        String header = null, input = null, signature = null;
        for (Object p : (List<Object>) op.get("parameters")) {
            Map<String, Object> param = (Map<String, Object>) p;
            String name = (String) param.get("name");
            if ("Content-Digest".equals(name)) header = (String) param.get("example");
            if ("Signature-Input".equals(name)) input = (String) param.get("example");
            if ("Signature".equals(name)) signature = (String) param.get("example");
        }

        // 1. Content-Digest
        byte[] sha512 = MessageDigest.getInstance("SHA-512").digest(body.getBytes(StandardCharsets.UTF_8));
        String digest = "sha-512=:" + Base64.getEncoder().encodeToString(sha512) + ":";
        assertEquals(digest, header);

        // 2. Signature-Input parameters
        assertTrue(input.startsWith("sig1=("));
        assertTrue(input.contains("alg=\"hmac-sha256\"") && input.contains("tag=\"nexus-v1\"") && input.contains("keyid=\"" + ex.get("keyId") + "\""));

        // 3. RFC 9421 signature base, HMAC-SHA256
        String base = String.join("\n",
                "\"@method\": POST",
                "\"@authority\": " + authority,
                "\"@path\": " + CALLBACK,
                "\"@query\": ?",
                "\"content-type\": application/json",
                "\"content-digest\": " + digest,
                "\"@signature-params\": " + input.substring("sig1=".length()));
        assertEquals(ex.get("signatureBase"), base);
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(((String) ex.get("secret")).getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String expected = "sig1=:" + Base64.getEncoder().encodeToString(mac.doFinal(base.getBytes(StandardCharsets.UTF_8))) + ":";
        assertTrue(MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), signature.getBytes(StandardCharsets.UTF_8)));
    }
}
