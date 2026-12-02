package com.nexuspay.fxp.gatewayclient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.boot.ssl.NoSuchSslBundleException;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.boot.ssl.DefaultSslBundleRegistry;

class NexusRateClientTest {

    @Test
    void withoutABundleNameNoSslBundleIsLookedUp() {
        AtomicInteger lookups = new AtomicInteger();
        new NexusRateClient("http://hub:8443", Duration.ofSeconds(1), " ", () -> {
            lookups.incrementAndGet();
            return new DefaultSslBundleRegistry();
        });
        assertEquals(0, lookups.get());
    }

    @Test
    void aNamedBundleThatDoesNotExistFailsAtStartup() {
        SslBundles none = new DefaultSslBundleRegistry();
        assertThrows(NoSuchSslBundleException.class,
                () -> new NexusRateClient("https://hub:8443", Duration.ofSeconds(1), "nexuspay", () -> none));
    }
}
