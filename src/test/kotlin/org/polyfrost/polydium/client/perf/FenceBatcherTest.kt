package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 && < 26.2 {
/*import com.mojang.renderpearl.api.commands.GpuFence
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.function.Supplier

class FenceBatcherTest {
    private class FakeFence : GpuFence {
        var closes = 0
        var waits = 0

        override fun close() {
            closes++
        }

        override fun awaitCompletion(timeout: Long): Boolean {
            waits++
            return true
        }
    }

    @Test
    fun `shares one fence across rotates after the swap and closes it once`() {
        val created = mutableListOf<FakeFence>()
        FenceBatcher.factory = Supplier { FakeFence().also(created::add) }
        FenceBatcher.glFlush = Runnable {}
        FenceBatcher.flush()
        created.clear()

        FenceBatcher.swapped()
        val a = FenceBatcher.defer(Any())
        val b = FenceBatcher.defer(Any())
        val c = FenceBatcher.defer(Any())
        FenceBatcher.flush()
        assertEquals(1, created.size)

        assertTrue(a.awaitCompletion(Long.MAX_VALUE))
        assertTrue(b.awaitCompletion(Long.MAX_VALUE))
        assertEquals(1, created[0].waits)
        a.close()
        b.close()
        b.close()
        assertEquals(0, created[0].closes)
        c.close()
        assertEquals(1, created[0].closes)

        FenceBatcher.swapped()
        val early = FenceBatcher.defer(Any())
        early.awaitCompletion(Long.MAX_VALUE)
        assertEquals(2, created.size)
        assertEquals(1, created[1].waits)
        early.close()
        assertEquals(1, created[1].closes)

        FenceBatcher.flush()
        FenceBatcher.swapped()
        val dropped = FenceBatcher.defer(Any())
        dropped.close()
        FenceBatcher.flush()
        assertEquals(2, created.size)
    }

    @Test
    fun `flushes commands before waiting on a fence created mid-frame`() {
        // like GL, a wait on a fence whose command was never flushed never completes
        val created = mutableListOf<UnflushedFence>()
        FenceBatcher.factory = Supplier { UnflushedFence().also(created::add) }
        FenceBatcher.glFlush = Runnable { created.forEach { it.flushed = true } }
        FenceBatcher.flush()

        FenceBatcher.swapped()
        assertTrue(FenceBatcher.defer(Any()).awaitCompletion(Long.MAX_VALUE))
        FenceBatcher.flush()
    }

    @Test
    fun `fences a ring that rotates twice after the swap at its second rotate`() {
        val created = mutableListOf<FakeFence>()
        FenceBatcher.factory = Supplier { FakeFence().also(created::add) }
        FenceBatcher.glFlush = Runnable {}
        FenceBatcher.flush()
        created.clear()

        FenceBatcher.swapped()
        val ring = Any()
        val other = FenceBatcher.defer(Any())
        val first = FenceBatcher.defer(ring)
        assertEquals(0, created.size)
        val second = FenceBatcher.defer(ring)
        assertEquals(1, created.size)

        assertTrue(first.awaitCompletion(Long.MAX_VALUE))
        assertTrue(other.awaitCompletion(Long.MAX_VALUE))
        assertEquals(1, created.size)
        assertEquals(1, created[0].waits)

        FenceBatcher.flush()
        assertEquals(2, created.size)
        assertTrue(second.awaitCompletion(Long.MAX_VALUE))
        assertEquals(1, created[1].waits)
        other.close()
        first.close()
        second.close()
        assertEquals(1, created[0].closes)
        assertEquals(1, created[1].closes)
    }

    @Test
    fun `fences rotates outside the swap window at the rotate`() {
        val created = mutableListOf<FakeFence>()
        FenceBatcher.factory = Supplier { FakeFence().also(created::add) }
        FenceBatcher.glFlush = Runnable {}
        FenceBatcher.swapped()
        FenceBatcher.flush()
        created.clear()

        var flushes = 0
        FenceBatcher.glFlush = Runnable { flushes++ }

        val ring = Any()
        val first = FenceBatcher.defer(ring)
        assertSame(created[0], first)
        val second = FenceBatcher.defer(ring)
        val other = FenceBatcher.defer(Any())
        assertEquals(3, created.size)
        assertSame(created[1], second)
        assertSame(created[2], other)

        FenceBatcher.swapped()
        val afterSwap = FenceBatcher.defer(Any())
        FenceBatcher.flush()
        assertEquals(4, created.size)

        assertTrue(first.awaitCompletion(Long.MAX_VALUE))
        assertEquals(1, created[0].waits)
        assertEquals(0, created[3].waits)
        assertEquals(0, flushes)
        first.close()
        second.close()
        other.close()
        afterSwap.close()
        created.forEach { assertEquals(1, it.closes) }
    }

    @Test
    fun `flushes before waiting on fences created by a repeated rotate or after the swap`() {
        val created = mutableListOf<UnflushedFence>()
        FenceBatcher.factory = Supplier { UnflushedFence().also(created::add) }
        FenceBatcher.glFlush = Runnable { created.forEach { it.flushed = true } }
        val swap = { created.forEach { it.flushed = true }; FenceBatcher.swapped() }
        swap()
        FenceBatcher.flush()

        swap()
        val ring = Any()
        val first = FenceBatcher.defer(ring)
        FenceBatcher.defer(ring)
        FenceBatcher.defer(ring)
        assertTrue(first.awaitCompletion(Long.MAX_VALUE))
        FenceBatcher.flush()

        swap()
        val last = FenceBatcher.defer(Any())
        FenceBatcher.flush()
        assertTrue(last.awaitCompletion(Long.MAX_VALUE))
    }

    private class UnflushedFence : GpuFence {
        var flushed = false

        override fun close() {}

        override fun awaitCompletion(timeout: Long) = flushed
    }
}
*///?}
