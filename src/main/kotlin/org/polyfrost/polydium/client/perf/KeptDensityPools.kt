package org.polyfrost.polydium.client.perf

//? if >= 26.3 {
import com.google.common.cache.CacheBuilder
import java.time.Duration
import net.minecraft.world.level.levelgen.densityfunction.DensityBufferPool

object KeptDensityPools {
    private val poolsByThread = CacheBuilder.newBuilder()
        .softValues()
        .expireAfterAccess(Duration.ofSeconds(10))
        .build<Thread, DensityBufferPool>()

    @JvmStatic fun keep(pool: DensityBufferPool) = poolsByThread.put(Thread.currentThread(), pool)

    fun releaseIdle() = poolsByThread.cleanUp()
}
//?}
