package org.polyfrost.polydium.client.perf;

//? if < 26.1 {
/*import org.lwjgl.glfw.GLFW;
import org.polyfrost.polydium.compat.Mods;

import java.util.concurrent.locks.LockSupport;

public final class PreciseFrameLimiter {
    private static final long SPIN_NANOS = 500_000L;
    private static final long MAX_OVERSHOOT_SAMPLE = 25_000_000L;
    private static final long MAX_AVERAGE_OVERSHOOT = 2_000_000L;
    private static final boolean POLL_EVENTS = !ixerisActive();
    private static long lastFrame = System.nanoTime();
    private static long averageOvershoot;

    private PreciseFrameLimiter() {
    }

    public static void limit(int fps) {
        long interval = 1_000_000_000L / fps;
        long due = lastFrame + interval;
        long remaining;
        boolean parked = false;
        while ((remaining = due - System.nanoTime()) > 0L) {
            if (remaining > averageOvershoot + SPIN_NANOS) {
                long sleep = remaining - averageOvershoot - SPIN_NANOS;
                long start = System.nanoTime();
                LockSupport.parkNanos(sleep);
                parked = true;
                averageOvershoot = averageOvershoot(averageOvershoot, System.nanoTime() - start - sleep);
                if (POLL_EVENTS) {
                    GLFW.glfwPollEvents();
                }
            } else {
                Thread.onSpinWait();
            }
        }
        if (!parked) {
            averageOvershoot -= averageOvershoot >> 4;
        }
        lastFrame = due(lastFrame, System.nanoTime(), interval);
    }

    private static boolean ixerisActive() {
        if (!Mods.loaded("ixeris")) {
            return false;
        }
        try {
            Object config = Class.forName("me.decce.ixeris.core.Ixeris").getMethod("getConfig").invoke(null);
            return (boolean) config.getClass().getMethod("isEnabled").invoke(config);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    static long due(long last, long now, long interval) {
        long due = last + interval;
        return now - due > interval ? now - interval : due;
    }

    static long averageOvershoot(long average, long overshoot) {
        if (overshoot <= 0L || overshoot >= MAX_OVERSHOOT_SAMPLE) {
            return average;
        }
        return Math.min((long) (0.1 * overshoot + 0.9 * average), MAX_AVERAGE_OVERSHOOT);
    }

    public static void main(String[] args) {
        check(averageOvershoot(0L, 1_000_000L) == 100_000L, "oversleep raises the margin");
        check(averageOvershoot(500_000L, -1L) == 500_000L, "early wake keeps the margin");
        check(averageOvershoot(500_000L, 30_000_000L) == 500_000L, "stall spikes are ignored");
        check(averageOvershoot(1_990_000L, 20_000_000L) == MAX_AVERAGE_OVERSHOOT, "margin is capped");
        check(due(0L, 400L, 1000L) == 1000L, "early frame waits for the schedule");
        check(due(0L, 1500L, 1000L) == 1000L, "late frame does not wait and keeps the schedule");
        check(due(0L, 2000L, 1000L) == 1000L, "exactly one interval behind keeps the schedule");
        check(due(0L, 2001L, 1000L) == 1001L, "a long stall keeps only one interval of catch-up");
    }

    private static void check(boolean ok, String what) {
        if (!ok) {
            throw new AssertionError(what);
        }
    }
}
*///?}
