package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.function.Supplier

class TextureTickDeferTest {
    private fun frame(ticks: Boolean): Int {
        var ran = if (TextureTickDefer.takePending()) 1 else 0
        if (ticks && TextureTickDefer.atTick()) ran++
        return ran
    }

    @Test
    fun `each step runs once, one frame late`() {
        TextureTickDefer.takePending()
        val ticks = listOf(true, false, false, true, true, true, false, true, false)
        val ran = ticks.map { frame(it) }
        assertEquals(listOf(0, 1, 0, 0, 1, 1, 1, 0, 1), ran)
        assertEquals(ticks.count { it }, ran.sum())
    }

    @Test
    fun `animation filter matches Sodium Extra's scan`() {
        val on = Supplier { true }
        val off = Supplier { false }
        val lists = linkedMapOf<Supplier<Boolean>, List<String>>(off to listOf("water_still", "water_flow"), on to listOf("lava_still", "water_flow"))
        val filter = AnimationFilter.invert(lists)!!
        fun scan(name: String) = lists.entries.firstOrNull { name in it.value }?.key?.get() ?: true
        for (name in listOf("water_still", "water_flow", "lava_still", "fire_0"))
            assertEquals(scan(name), AnimationFilter.shouldAnimate(filter, name), name)
        assertEquals(null, AnimationFilter.invert(mapOf("not a supplier" to listOf("x"))))
    }
}
