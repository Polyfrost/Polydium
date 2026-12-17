package org.polyfrost.polydium.client.perf;

public final class TextureTickDefer {
    private static boolean pending;

    private TextureTickDefer() {
    }

    public static boolean atTick() {
        boolean was = pending;
        pending = true;
        return was;
    }

    public static boolean takePending() {
        boolean was = pending;
        pending = false;
        return was;
    }
}
