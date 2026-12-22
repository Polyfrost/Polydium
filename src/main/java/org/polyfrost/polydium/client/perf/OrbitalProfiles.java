package org.polyfrost.polydium.client.perf;

import java.util.Map;

public final class OrbitalProfiles {
    /** Orbital's own live map of disguised players, or null until Orbital first reads it. */
    public static volatile Map<?, ?> nullified;

    private OrbitalProfiles() {
    }
}
