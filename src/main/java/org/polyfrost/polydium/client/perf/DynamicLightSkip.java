package org.polyfrost.polydium.client.perf;

import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.LoggerFactory;

public final class DynamicLightSkip {
    private static final AtomicBoolean LOGGED = new AtomicBoolean();
    /** Plain on purpose: a thread that still sees false only asks {@link #LOGGED} once more. */
    public static boolean logged;

    private DynamicLightSkip() {
    }

    public static void log() {
        logged = true;
        if (LOGGED.compareAndSet(false, true))
            LoggerFactory.getLogger("polydium/perf").info("Skipping dynamic light lookups while there are no light sources");
    }
}
