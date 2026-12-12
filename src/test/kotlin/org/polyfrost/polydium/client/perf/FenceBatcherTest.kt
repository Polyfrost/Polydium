package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 && < 26.2 {
/*import com.mojang.renderpearl.api.commands.GpuFence
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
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

    @BeforeEach
    fun reset() {
        FenceBatcher.factory = Supplier { FakeFence() }
        FenceBatcher.glFlush = Runnable {}
        FenceBatcher.endFrame()
        FenceBatcher.endFrame()
    }

    @Test
    fun `shares one fence per frame and closes it once`() {
        val created = mutableListOf<FakeFence>()
        FenceBatcher.factory = Supplier { FakeFence().also(created::add) }
        FenceBatcher.glFlush = Runnable {}
        FenceBatcher.flush()
        created.clear()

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

        val early = FenceBatcher.defer(Any())
        early.awaitCompletion(Long.MAX_VALUE)
        assertEquals(2, created.size)
        assertEquals(1, created[1].waits)
        early.close()
        assertEquals(1, created[1].closes)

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

        assertTrue(FenceBatcher.defer(Any()).awaitCompletion(Long.MAX_VALUE))
    }

    @Test
    fun `fences a ring that rotates twice in one frame at its second rotate`() {
        val created = mutableListOf<FakeFence>()
        FenceBatcher.factory = Supplier { FakeFence().also(created::add) }
        FenceBatcher.glFlush = Runnable {}
        FenceBatcher.flush()
        created.clear()

        val ring = Any()
        val other = FenceBatcher.defer(Any())
        val first = FenceBatcher.defer(ring)
        assertEquals(0, created.size)
        val second = FenceBatcher.defer(ring)
        assertEquals(2, created.size)

        assertTrue(first.awaitCompletion(Long.MAX_VALUE))
        assertTrue(other.awaitCompletion(Long.MAX_VALUE))
        assertEquals(2, created.size)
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
    fun `gives a ring that rotated twice in one frame its own fence at every later rotate`() {
        val created = mutableListOf<FakeFence>()
        FenceBatcher.factory = Supplier { FakeFence().also(created::add) }
        FenceBatcher.glFlush = Runnable {}
        FenceBatcher.flush()
        created.clear()

        val ring = Any()
        FenceBatcher.defer(ring)
        FenceBatcher.defer(ring)
        FenceBatcher.endFrame()
        created.clear()

        val other = FenceBatcher.defer(Any())
        val next = FenceBatcher.defer(ring)
        assertEquals(1, created.size)
        val again = FenceBatcher.defer(ring)
        assertEquals(2, created.size)
        FenceBatcher.endFrame()
        assertEquals(3, created.size)

        assertTrue(next.awaitCompletion(Long.MAX_VALUE))
        assertEquals(1, created[0].waits)
        next.close()
        assertEquals(1, created[0].closes)
        again.close()
        other.close()
        assertEquals(1, created[1].closes)
        assertEquals(1, created[2].closes)
    }

    @Test
    fun `batches a ring again after a frame where it rotated once`() {
        val created = mutableListOf<FakeFence>()
        FenceBatcher.factory = Supplier { FakeFence().also(created::add) }

        val ring = Any()
        FenceBatcher.defer(ring).close()
        FenceBatcher.defer(ring).close()
        FenceBatcher.endFrame()

        FenceBatcher.defer(ring).close()
        assertEquals(2, created.size)
        FenceBatcher.endFrame()
        assertEquals(2, created.size)

        val batched = FenceBatcher.defer(ring)
        val other = FenceBatcher.defer(Any())
        assertEquals(2, created.size)
        FenceBatcher.endFrame()
        assertEquals(3, created.size)
        batched.close()
        other.close()
        assertEquals(1, created[2].closes)
    }

    @Test
    fun `flushes before waiting on fences created by a repeated rotate or after the swap`() {
        val created = mutableListOf<UnflushedFence>()
        FenceBatcher.factory = Supplier { UnflushedFence().also(created::add) }
        FenceBatcher.glFlush = Runnable { created.forEach { it.flushed = true } }
        val swap = { created.forEach { it.flushed = true }; FenceBatcher.swapped() }
        swap()
        FenceBatcher.flush()

        val ring = Any()
        val first = FenceBatcher.defer(ring)
        FenceBatcher.defer(ring)
        FenceBatcher.defer(ring)
        assertTrue(first.awaitCompletion(Long.MAX_VALUE))

        val beforeSwap = FenceBatcher.defer(ring)
        swap()
        FenceBatcher.defer(ring)
        FenceBatcher.flush()
        assertTrue(beforeSwap.awaitCompletion(Long.MAX_VALUE))

        val last = FenceBatcher.defer(Any())
        swap()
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
