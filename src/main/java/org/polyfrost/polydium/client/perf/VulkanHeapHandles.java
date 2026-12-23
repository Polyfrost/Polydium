package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import java.util.Map;

public final class VulkanHeapHandles {
    private static final LongOpenHashSet WRITTEN = new LongOpenHashSet();
    private static int closes;

    private VulkanHeapHandles() {
    }

    public static void written(long view, long sampler) {
        if (view != 0L) {
            WRITTEN.add(view);
        }
        if (sampler != 0L) {
            WRITTEN.add(sampler);
        }
    }

    public static void closed(long handle) {
        if (WRITTEN.contains(handle)) {
            WRITTEN.clear();
            closes++;
        }
    }

    public static int forgetStale(Map<?, ?> written, int seenCloses) {
        if (seenCloses != closes) {
            written.clear();
        }
        return closes;
    }
}
//?}
