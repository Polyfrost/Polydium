package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OpaqueSkinsTest {
    @Test
    fun `only fully opaque and fully clear pixels count`() {
        assertTrue(OpaqueSkins.isOpaqueOrClear(intArrayOf(0, 0x00FFFFFF, -1, 0xFF000000.toInt())))
        assertFalse(OpaqueSkins.isOpaqueOrClear(intArrayOf(-1, 0x01000000)))
        assertFalse(OpaqueSkins.isOpaqueOrClear(intArrayOf(-1, 0xFE000000.toInt())))
    }
}
//?}
