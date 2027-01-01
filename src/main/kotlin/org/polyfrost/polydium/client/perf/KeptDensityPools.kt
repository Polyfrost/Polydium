package org.polyfrost.polydium.client.perf

//? if >= 26.3 {
import java.lang.ref.SoftReference
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import net.minecraft.world.level.levelgen.densityfunction.DensityBufferPool

object KeptDensityPools {
    private val IDLE_NANOS = TimeUnit.SECONDS.toNanos(10)
    private val keptByThread = ConcurrentHashMap<Thread, KeptPool>()

    @JvmStatic fun keep(pool: DensityBufferPool) = keep(pool, System.nanoTime())

    fun releaseIdle() = releaseIdle(System.nanoTime())

    internal fun keep(pool: DensityBufferPool, now: Long) {
        val thread = Thread.currentThread()
        val kept = keptByThread[thread]
        if (kept != null && kept.pool.get() === pool) kept.lastUsed = now
        else keptByThread[thread] = KeptPool(SoftReference(pool), now)
    }

    internal fun releaseIdle(now: Long) {
        keptByThread.values.removeIf { now - it.lastUsed > IDLE_NANOS }
    }

    internal fun isKept(pool: DensityBufferPool): Boolean = keptByThread.values.any { it.pool.get() === pool }

    private class KeptPool(val pool: SoftReference<DensityBufferPool>, @Volatile var lastUsed: Long)
}
//?}
