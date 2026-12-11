package org.polyfrost.polydium.compat;

import net.caffeinemc.mods.sodium.client.compatibility.workarounds.Workarounds;

public final class SodiumWorkarounds {
    private static volatile Boolean intelBlitCrashWhenUnfocused;

    private SodiumWorkarounds() {
    }

    public static boolean intelBlitCrashWhenUnfocused() {
        Boolean enabled = intelBlitCrashWhenUnfocused;

        if (enabled == null)
            intelBlitCrashWhenUnfocused = enabled = Mods.loaded("sodium") && Probe.intelBlitCrashWhenUnfocused();

        return enabled;
    }

    private static final class Probe {
        static boolean intelBlitCrashWhenUnfocused() {
            try {
                return Workarounds.isWorkaroundEnabled(Workarounds.Reference.INTEL_FRAMEBUFFER_BLIT_CRASH_WHEN_UNFOCUSED);
            } catch (LinkageError e) {
                return false;
            }
        }
    }
}
