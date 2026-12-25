package org.polyfrost.polydium.client.perf

object BufferGrowth {
    @JvmStatic fun growth(capacity: Long, vanilla: Long): Long = Math.max(vanilla, capacity shr 1)

    @JvmStatic fun growth(capacity: Int, vanilla: Int): Int = Math.max(vanilla, Math.min(capacity shr 1, Int.MAX_VALUE - capacity))
}
