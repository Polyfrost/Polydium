package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import it.unimi.dsi.fastutil.longs.LongOpenHashSet

object VulkanHeapHandles {
    private val WRITTEN = LongOpenHashSet()
    private var closes = 0

    @JvmStatic fun written(view: Long, sampler: Long) {
        if (view != 0L) WRITTEN.add(view)
        if (sampler != 0L) WRITTEN.add(sampler)
    }

    @JvmStatic fun closed(handle: Long) {
        if (WRITTEN.contains(handle)) {
            WRITTEN.clear()
            closes++
        }
    }

    @JvmStatic fun forgetStale(written: MutableMap<*, *>, seenCloses: Int): Int {
        if (seenCloses != closes) written.clear()
        return closes
    }
}
//?}
