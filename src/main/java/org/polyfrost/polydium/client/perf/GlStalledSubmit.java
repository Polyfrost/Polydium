package org.polyfrost.polydium.client.perf;

//? if >= 26.3 && < 26.4 {
/*public final class GlStalledSubmit {
    private static Encoder stalled;

    private GlStalledSubmit() {
    }

    public static void stall(Encoder encoder) {
        stalled = encoder;
    }

    public static void clear() {
        stalled = null;
    }

    public static boolean blocksFrame() {
        return stalled != null && !stalled.polydium$finishStalledSubmit();
    }

    public interface Encoder {
        boolean polydium$finishStalledSubmit();
    }
}
*///?}
