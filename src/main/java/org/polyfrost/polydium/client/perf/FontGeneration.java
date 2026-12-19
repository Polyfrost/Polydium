package org.polyfrost.polydium.client.perf;

public final class FontGeneration {
    private static volatile int generation;

    private FontGeneration() {
    }

    public static int get() {
        return generation;
    }

    @SuppressWarnings("NonAtomicVolatileUpdate") // only one thread writes it; readers just need visibility
    public static void bump() {
        generation++;
    }
}
