package org.polyfrost.polydium.client.perf;

import java.util.Map;

public final class TotemCounterPops {
    /** TotemCounter's own live pop counts by player UUID, or null until the mod first reads them. */
    public static Map<?, ?> pops;

    private TotemCounterPops() {
    }
}
