package com.nexuspay.fxp.callback;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.Base64;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Checks a NexusPay callback the way spec 11.11 tells an FXP to: {@code Content-Digest} (SHA-512 of the raw body), then an
 * RFC 9421 {@code hmac-sha256} signature with tag {@code nexus-v1} over method, authority, path, query, content type and
 * digest, then the {@code expires} time. This mirrors NexusPay's own signer ({@code core.SignHMAC} in nexuspay-gateway).
 */
@Component
public class CallbackVerifier {

    /** Why a callback failed, or empty when it verified. */
    public record Request(String method, String authority, String path, String query, String contentType,
                          String contentDigest, String signatureInput, String signature, byte[] body) { }

    private static final Pattern PARAMS = Pattern.compile(
            "^sig1=(\\(\"@method\" \"@authority\" \"@path\" \"@query\" \"content-type\" \"content-digest\"\\);.*)$");
    private static final Pattern NUMBER = Pattern.compile(";(created|expires)=(\\d+)");
    private static final Pattern STRING = Pattern.compile(";(keyid|alg|tag)=\"([^\"]*)\"");

    private final String keyId;
    private final byte[] secret;
    private final Clock clock;

    @Autowired
    public CallbackVerifier(@Value("${fxp.callback.key-id:fxp-key-1}") String keyId,
                            @Value("${fxp.callback.secret:}") String secret) {
        this(keyId, secret, Clock.systemUTC());
    }

    public CallbackVerifier(String keyId, String secret, Clock clock) {
        this.keyId = keyId;
        this.secret = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        this.clock = clock;
    }

    public boolean configured() {
        return secret.length > 0;
    }

    /** Empty if the callback is genuine; otherwise the reason it is not. */
    public Optional<String> problem(Request r) {
        if (!configured()) {
            return Optional.of("no callback secret configured (fxp.callback.secret / FXP_CALLBACK_SECRET)");
        }
        if (r.contentDigest() == null || r.signatureInput() == null || r.signature() == null) {
            return Optional.of("Content-Digest, Signature-Input and Signature are required");
        }
        String digest = "sha-512=:" + Base64.getEncoder().encodeToString(sha512(r.body())) + ":";
        if (!constantTimeEquals(digest, r.contentDigest().trim())) {
            return Optional.of("Content-Digest does not match the body");
        }
        Matcher m = PARAMS.matcher(r.signatureInput().trim());
        if (!m.matches()) {
            return Optional.of("Signature-Input must be sig1 over the NexusPay covered components");
        }
        String params = m.group(1);
        String kid = param(STRING, params, "keyid");
        if (!keyId.equals(kid) || !"hmac-sha256".equals(param(STRING, params, "alg")) || !"nexus-v1".equals(param(STRING, params, "tag"))) {
            return Optional.of("unknown keyid, alg or tag");
        }
        String expires = param(NUMBER, params, "expires");
        if (expires == null || param(NUMBER, params, "created") == null) {
            return Optional.of("created and expires are required");
        }
        if (clock.instant().getEpochSecond() > Long.parseLong(expires)) {
            return Optional.of("signature expired");
        }
        String base = signatureBase(r, digest, params);
        String expected = "sig1=:" + Base64.getEncoder().encodeToString(hmac(base)) + ":";
        if (!constantTimeEquals(expected, r.signature().trim())) {
            return Optional.of("signature does not verify");
        }
        return Optional.empty();
    }

    /** The RFC 9421 signature base, line for line as NexusPay builds it. */
    static String signatureBase(Request r, String digest, String params) {
        String path = r.path() == null || r.path().isEmpty() ? "/" : r.path();
        return String.join("\n",
                "\"@method\": " + r.method(),
                "\"@authority\": " + r.authority().toLowerCase(java.util.Locale.ROOT),
                "\"@path\": " + path,
                "\"@query\": ?" + (r.query() == null ? "" : r.query()),
                "\"content-type\": " + (r.contentType() == null ? "" : r.contentType()),
                "\"content-digest\": " + digest,
                "\"@signature-params\": " + params);
    }

    private static String param(Pattern p, String params, String name) {
        Matcher m = p.matcher(params);
        while (m.find()) {
            if (m.group(1).equals(name)) {
                return m.group(2);
            }
        }
        return null;
    }

    private byte[] hmac(String base) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(base.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static byte[] sha512(byte[] body) {
        try {
            return MessageDigest.getInstance("SHA-512").digest(body);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
