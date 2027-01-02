package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BoundedParticleDequeTest {
    @Test
    fun `a huge limit allocates nothing up front`() {
        val queue = BoundedParticleDeque<Int>(Int.MAX_VALUE)
        repeat(20000, queue::add)
        assertEquals(20000, queue.size)
        assertTrue(ParticleReservoir.accepts(queue))
    }

    @Test
    fun `every way of adding drops the oldest at the limit`() {
        val queue = BoundedParticleDeque<Int>(3)
        queue.add(0)
        queue.offer(1)
        queue.addAll(listOf(2, 3, 4))
        assertEquals(listOf(2, 3, 4), queue.toList())
        assertFalse(ParticleReservoir.accepts(queue))
    }
}
