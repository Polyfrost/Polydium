package org.polyfrost.polydium.client.perf;

public final class ArenaPacing {
    private static final long FULL_BUDGET_NANOS = 16_666_667L;
    // Sodium grants one copy per 32 MiB, so anything lower would round down to no copies at all
    private static final long MIN_BYTES = 32L << 20;

    private ArenaPacing() {
    }

    public static long pace(long bytes, long elapsedNanos) {
        if (elapsedNanos < 0 || elapsedNanos >= FULL_BUDGET_NANOS)
            return bytes;

        return Math.max(MIN_BYTES, (long) (bytes * ((double) elapsedNanos / FULL_BUDGET_NANOS)));
    }
}
