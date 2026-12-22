package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.ByteBuffer

class IrisUniformMemoTest {
    private val memo = IrisUniformMemo()
    private val data = ByteBuffer.allocate(32)

    @Test
    fun `only a new or changed value is uploaded`() {
        assertTrue(memo.changed("zero", data, 0, 16))
        assertFalse(memo.changed("zero", data, 0, 16))
        data.putFloat(12, 1f)
        assertTrue(memo.changed("zero", data, 0, 16))
        assertFalse(memo.changed("zero", data, 0, 16))
        assertTrue(memo.changed("other", data, 0, 16))
        data.putFloat(16, 1f)
        assertFalse(memo.changed("zero", data, 0, 16))
    }

    @Test
    fun `a value past the end of the data is always uploaded`() {
        assertTrue(memo.changed("short", data, 24, 16))
        assertTrue(memo.changed("short", data, 24, 16))
    }
}
