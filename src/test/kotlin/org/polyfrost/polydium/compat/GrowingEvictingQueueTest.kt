package org.polyfrost.polydium.compat

import com.google.common.collect.EvictingQueue
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GrowingEvictingQueueTest {
    @Test
    fun `evicts like Guava's queue`() {
        for (limit in intArrayOf(0, 1, 5, 20000)) {
            val guava = EvictingQueue.create<Int>(limit)
            val growing = GrowingEvictingQueue<Int>(limit)
            repeat(25000) {
                assertEquals(guava.add(it), growing.add(it))
            }
            assertEquals(guava.addAll(listOf(-1, -2, -3)), growing.addAll(listOf(-1, -2, -3)))
            assertEquals(guava.toList(), growing.toList())
            assertEquals(guava.remainingCapacity(), growing.remainingCapacity())
        }
    }

    @Test
    fun `takes a limit that can't be allocated`() {
        val queue = GrowingEvictingQueue<Int>(Int.MAX_VALUE)
        queue.add(1)
        assertEquals(Int.MAX_VALUE - 1, queue.remainingCapacity())
    }
}
