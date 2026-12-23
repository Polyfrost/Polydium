package org.polyfrost.polydium.client.perf;

import org.slf4j.LoggerFactory;

/**
 * Holds a client tick's animateTick call back, so it doesn't lengthen the frame that ran the tick.
 *
 * It runs at the start of the second frame after the tick, not the first: that one already runs the texture tick
 * (TextureTickDefer) and is the second longest. A tick that comes sooner runs the held call first, so every call runs
 * once and in order. A call for a level that is no longer the current one is dropped, and none runs while paused.
 */
public final class AnimateTickDefer {
    private static final int FRAMES = 2;

    private static Runnable held;
    private static Object heldLevel;
    private static int framesLeft;
    private static boolean logged;

    private AnimateTickDefer() {
    }

    public static boolean pending() {
        return held != null;
    }

    /** At a tick's own animateTick call. */
    public static void hold(Object level, Runnable call) {
        flush(level);
        held = call;
        heldLevel = level;
        framesLeft = FRAMES;
    }

    public static void frameStart(Object level, boolean paused) {
        if (held == null)
            return;
        if (heldLevel != level) {
            take();
        } else if (!paused && --framesLeft <= 0) {
            take().run();
            if (!logged) {
                logged = true;
                LoggerFactory.getLogger("polydium/perf").info("Running animateTick two frames after its client tick");
            }
        }
    }

    /** Runs a held call right away. */
    public static void flush(Object level) {
        if (held == null)
            return;
        boolean current = heldLevel == level;
        Runnable call = take();
        if (current)
            call.run();
    }

    private static Runnable take() {
        Runnable call = held;
        held = null;
        heldLevel = null;
        return call;
    }
}
