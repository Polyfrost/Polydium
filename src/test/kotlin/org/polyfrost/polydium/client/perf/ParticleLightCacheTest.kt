package org.polyfrost.polydium.client.perf

import net.minecraft.core.BlockPos
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.ConcurrentHashMap

class ParticleLightCacheTest {
    @Test
    fun `leaves a new cache empty`() {
        val cache = ConcurrentHashMap<BlockPos, Int>()
        ParticleLightCache.allocate(cache)
        assertTrue(cache.isEmpty())
    }

    @Test
    fun `keeps a light value that is already cached`() {
        val cache = ConcurrentHashMap<BlockPos, Int>()
        cache[BlockPos.ZERO] = 15
        ParticleLightCache.allocate(cache)
        assertEquals(15, cache[BlockPos.ZERO])
    }
}
