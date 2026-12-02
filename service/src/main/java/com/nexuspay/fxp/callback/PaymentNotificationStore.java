package com.nexuspay.fxp.callback;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** Received payment notifications, in memory, keyed by UETR: a repeat is ignored (idempotent by UETR). */
@Component
public class PaymentNotificationStore {

    /** One notification as received; {@code demo} when it came marked {@code X-Demo-Mode}. */
    public record Received(PaymentCompleted notification, boolean demo, Instant receivedAt) { }

    private final Map<String, Received> byUetr = new ConcurrentHashMap<>();

    /** True if new, false if this UETR was already received. */
    public boolean add(PaymentCompleted n, boolean demo, Instant at) {
        return byUetr.putIfAbsent(n.uetr(), new Received(n, demo, at)) == null;
    }

    public List<Received> all() {
        return byUetr.values().stream().sorted(Comparator.comparing(Received::receivedAt)).toList();
    }
}
