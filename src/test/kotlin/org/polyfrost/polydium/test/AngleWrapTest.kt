package org.polyfrost.polydium.test

import net.minecraft.util.Mth
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AngleWrapTest {
    /**
     * Vanilla's method, the same in every version.
     */
    private fun vanilla(angle: Float): Float {
        var wrapped = angle % 360f
        if (wrapped >= 180f) wrapped -= 360f
        if (wrapped < -180f) wrapped += 360f
        return wrapped
    }

    private fun check(angle: Float) = assertEquals(vanilla(angle).toRawBits(), Mth.wrapDegrees(angle).toRawBits()) { "wrapDegrees($angle)" }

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
