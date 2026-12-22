package org.polyfrost.polydium.client.perf;

import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;
import org.slf4j.LoggerFactory;

public final class AngleWrap {
    private static boolean pending = !PolydiumMixinPlugin.isDisabled("org.polyfrost.polydium.mixin.client.perf.MixinAngleWrapFastPath");

    private AngleWrap() {
    }

    /** From the client tick, since the fast path itself is too hot to log from. */
    public static void logOnce() {
        if (pending && PolydiumToggles.angleWrapFastPath) {
            pending = false;
            LoggerFactory.getLogger("polydium/perf").info("Fast angle wrap active");
        }
    }
}
