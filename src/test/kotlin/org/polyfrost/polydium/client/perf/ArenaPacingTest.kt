package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ArenaPacingTest {
    private val gib = 1L shl 30

    @Test
    fun `slow frames and the first update keep the full budget`() {
        assertEquals(gib, ArenaPacing.pace(gib, 50_000_000L))
        assertEquals(gib, ArenaPacing.pace(gib, 16_666_667L))
        assertEquals(gib, ArenaPacing.pace(gib, -5L))
    }

    @Test
    fun `fast frames share the budget but always allow one copy`() {
        assertEquals(gib / 2.0, ArenaPacing.pace(gib, 8_333_333L).toDouble(), 1000.0)
        assertEquals(32L shl 20, ArenaPacing.pace(gib, 0L))
    }
}
