package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class BlockEntityLightTest {
    private fun gen(sectionX: Int, sectionY: Int, sectionZ: Int) =
        BlockEntityLight.generation(sectionX shl 4, sectionY shl 4, sectionZ shl 4)

    @BeforeEach
    fun reset() = BlockEntityLight.clear()

    @Test
    fun `invalidateAround changes exactly the 27 neighbours`() {
        val before = (-3..3).flatMap { x -> (-3..3).flatMap { y -> (-3..3).map { z -> Triple(x, y, z) to gen(x, y + 10, z) } } }.toMap()
        BlockEntityLight.invalidateAround(0, 10, 0)
        for ((pos, old) in before) {
            val (x, y, z) = pos
            val inside = x in -1..1 && y in -1..1 && z in -1..1
            if (inside) assertNotEquals(old, gen(x, y + 10, z), "$pos") else assertEquals(old, gen(x, y + 10, z), "$pos")
        }
    }

    @Test
    fun `growing a column keeps older generations`() {
        BlockEntityLight.invalidateAround(5, 0, 5)
        val low = gen(5, -1, 5)
        for (y in 1..40) BlockEntityLight.invalidateAround(5, y, 5)
        for (y in -60 downTo -100) BlockEntityLight.invalidateAround(5, y, 5)
        assertEquals(low, gen(5, -1, 5))
        assertNotEquals(gen(5, -1, 5), gen(5, 41, 5))
        assertEquals(gen(5, -100, 5), gen(5, -101, 5))
        assertEquals(gen(5, -200, 5), gen(5, 200, 5))
    }

    @Test
    fun `forgetChunk drops the whole column`() {
        val untouched = gen(-7, 3, 9)
        BlockEntityLight.invalidateAround(-7, 3, 9)
        BlockEntityLight.invalidateAround(-7, -40, 9)
        BlockEntityLight.forgetChunk(-7, 9)
        assertEquals(untouched, gen(-7, 3, 9))
        assertEquals(untouched, gen(-7, -40, 9))
        assertNotEquals(untouched, gen(-6, 3, 9))
    }

    @Test
    fun `clear invalidates everything`() {
        BlockEntityLight.invalidateAround(100, 4, 100)
        val old = gen(100, 4, 100)
        BlockEntityLight.clear()
        assertNotEquals(old, gen(100, 4, 100))
    }
}
