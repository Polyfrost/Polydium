package org.polyfrost.polydium.client.perf

//? if >= 26.3 {
import java.util.concurrent.TimeUnit
import net.minecraft.world.level.levelgen.densityfunction.DensityBufferPool
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class KeptDensityPoolsTest {
    private val pool = DensityBufferPool(20)

    @AfterEach fun clear() = KeptDensityPools.clear()

    @Test fun `a pool in use is kept`() {
        KeptDensityPools.keep(pool, 0)
        KeptDensityPools.keep(pool, seconds(9))
        KeptDensityPools.releaseIdle(seconds(18))
        assertTrue(KeptDensityPools.isKept(pool))
    }

    @Test fun `an idle pool is released`() {
        val used = DensityBufferPool(20)
        KeptDensityPools.keep(pool, 0)
        KeptDensityPools.keep(used, seconds(9))
        KeptDensityPools.releaseIdle(seconds(11))
        assertFalse(KeptDensityPools.isKept(pool))
        assertTrue(KeptDensityPools.isKept(used))
    }

    private fun seconds(count: Long) = TimeUnit.SECONDS.toNanos(count)
}
//?}
