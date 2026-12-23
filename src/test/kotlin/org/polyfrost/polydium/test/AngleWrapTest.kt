package org.polyfrost.polydium.test

import net.minecraft.util.Mth
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.PolydiumToggles

class AngleWrapTest {
    @AfterEach
    fun reset() {
        PolydiumToggles.angleWrapFastPath = true
    }

    private fun check(angle: Float) {
        PolydiumToggles.angleWrapFastPath = true
        val fast = Mth.wrapDegrees(angle).toRawBits()
        PolydiumToggles.angleWrapFastPath = false
        assertEquals(Mth.wrapDegrees(angle).toRawBits(), fast) { "wrapDegrees($angle)" }
    }

    @Test
    fun `matches vanilla around every edge`() {
        for (edge in listOf(0f, 180f, 360f, 540f, 720f, 36000f)) {
            for (start in listOf(edge, -edge)) {
                var up = start
                var down = start
                repeat(200) {
                    check(up)
                    check(down)
                    up = Math.nextUp(up)
                    down = Math.nextDown(down)
                }
            }
        }
    }

    @Test
    fun `matches vanilla for special values`() {
        for (angle in listOf(-0f, Float.MIN_VALUE, -Float.MIN_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            check(angle)
        }
        assertEquals((-0f).toRawBits(), Mth.wrapDegrees(-0f).toRawBits())
    }

    @Test
    fun `matches vanilla across all floats`() {
        // a prime step through all bit patterns
        var bits = Int.MIN_VALUE.toLong()
        while (bits <= Int.MAX_VALUE) {
            check(Float.fromBits(bits.toInt()))
            bits += 10007
        }
    }
}
