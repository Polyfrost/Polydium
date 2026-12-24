package org.polyfrost.polydium.compat

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.lwjgl.system.MemoryUtil

class PaddedDrawBuffersTest {
    private fun read(address: Long, count: Int) = List(count) { MemoryUtil.memGetInt(address + it * 4L) }

    @Test
    fun `a shorter list leaves nothing of the longer one behind it`() {
        PaddedDrawBuffers.pad(IntArray(16) { 0x8CE0 + it })
        val address = PaddedDrawBuffers.pad(intArrayOf(0x8CE0, 0x8CE1))
        assertEquals(listOf(0x8CE0, 0x8CE1) + List(62) { 0 }, read(address, 64))
    }

    @Test
    fun `a list that is too long is not padded`() {
        assertEquals(0L, PaddedDrawBuffers.pad(IntArray(17)))
    }
}
