package org.polyfrost.polydium.client.perf;

/**
 * Moves the texture animation step of a client-tick frame to the start of the next frame, so the tick and the atlas
 * uploads don't add up in one slow frame. Every step still runs exactly once, in order, one frame late. Render thread only.
 */
public final class TextureTickDefer {
    private static boolean pending;

    private TextureTickDefer() {
    }

    /** At the texture step of a tick frame: how many steps to run now (a step still pending from an earlier frame runs first). */
    public static int atTick(boolean defer) {
        int now = pending ? 1 : 0;
        pending = defer;
        return defer ? now : now + 1;
    }

    /** At the start of a frame: whether the step deferred from the previous frame runs now. */
    public static boolean takePending() {
        boolean was = pending;
        pending = false;
        return was;
    }
}
