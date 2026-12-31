package org.polyfrost.polydium.client.perf

//? if >= 26.3 {
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import net.minecraft.world.level.levelgen.densityfunction.DensityBufferPool

object KeptDensityPools {
    private val IDLE_NANOS = TimeUnit.SECONDS.toNanos(10)
    private val lastUsed = ConcurrentHashMap<DensityBufferPool, Long>()

    @JvmStatic fun keep(pool: DensityBufferPool) = keep(pool, System.nanoTime())

    @JvmStatic fun releaseIdle() = releaseIdle(System.nanoTime())

    @JvmStatic fun clear() = lastUsed.clear()

    internal fun keep(pool: DensityBufferPool, now: Long) {
        lastUsed[pool] = now
    }

    internal fun releaseIdle(now: Long) {
        lastUsed.values.removeIf { now - it > IDLE_NANOS }
    }

    internal fun isKept(pool: DensityBufferPool): Boolean = lastUsed.containsKey(pool)
}
//?}
