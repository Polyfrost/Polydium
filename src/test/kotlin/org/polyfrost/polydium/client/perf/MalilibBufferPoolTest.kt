package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MalilibBufferPoolTest {
    private val closed = mutableListOf<String>()
    private val pool = MalilibBufferPool<String> { closed += it }

    @Test
    fun `buffer comes back once, for its exact size, after resting`() {
        assertTrue(pool.release("a", 64, 10))
        assertNull(pool.take(64, 12))
        assertNull(pool.take(32, 13))
        assertEquals("a", pool.take(64, 13))
        assertNull(pool.take(64, 13))
    }

    @Test
    fun `large buffers stay with the caller`() {
        assertFalse(pool.release("big", MalilibBufferPool.MAX_SIZE + 1, 0))
        assertNull(pool.take(MalilibBufferPool.MAX_SIZE + 1, 100))
    }

    @Test
    fun `idle and surplus buffers are closed oldest first`() {
        pool.release("idle", 64, 0)
        pool.release("first", 64, MalilibBufferPool.IDLE_FRAMES + 1L)
        assertEquals(listOf("idle"), closed)
        repeat(MalilibBufferPool.MAX_POOLED) { pool.release("b$it", 64, MalilibBufferPool.IDLE_FRAMES + 1L) }
        assertEquals(listOf("idle", "first"), closed)
    }
}
