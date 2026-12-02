package com.nexuspay.fxp.core;

/**
 * How a request runs, chosen by the caller's headers (the same scheme as source-psp and source-ips-operator).
 *
 * <ul>
 *   <li>{@link #MOCK} ({@code X-Test-Mode: true}): fxp stubs NexusPay itself and sends nothing;</li>
 *   <li>{@link #DEMO} ({@code X-Demo-Mode: true}): real calls to NexusPay, marked {@code X-Demo-Mode: true};</li>
 *   <li>{@link #LIVE} (no header): real calls.</li>
 * </ul>
 */
public enum Mode {
    MOCK, DEMO, LIVE;

    public static final String TEST_HEADER = "X-Test-Mode";
    public static final String DEMO_HEADER = "X-Demo-Mode";

    /** The mode from the two headers; both at once is a client error. */
    public static Mode of(String testHeader, String demoHeader) {
        boolean test = "true".equalsIgnoreCase(trim(testHeader));
        boolean demo = "true".equalsIgnoreCase(trim(demoHeader));
        if (test && demo) {
            throw new ApiException(400, "TE001", "INVALID_REQUEST", "send X-Test-Mode or X-Demo-Mode, not both");
        }
        return test ? MOCK : demo ? DEMO : LIVE;
    }

    private static String trim(String s) {
        return s == null ? null : s.trim();
    }
}
