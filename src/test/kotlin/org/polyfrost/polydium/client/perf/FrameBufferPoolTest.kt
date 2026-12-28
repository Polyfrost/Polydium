package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import com.mojang.renderpearl.api.commands.GpuFence
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FrameBufferPoolTest {
    private class Buffer(val size: Int) : AutoCloseable {
        var closed = 0
        override fun close() {
            closed++
        }
    }

    private class Fence : GpuFence {
        var signaled = false
        var closed = 0
        override fun awaitCompletion(timeoutMs: Long) = signaled
        override fun close() {
            closed++
        }
    }

    private val made = ArrayList<Buffer>()
    private val fences = ArrayList<Fence>()
    private val pool = FrameBufferPool<Buffer>({ Buffer(it).also(made::add) }, { Fence().also(fences::add) })

    @Test
    fun `a buffer is not reused before the GPU is done with its frame`() {
        val first = pool.acquire(64)
        pool.endFrame()
        val second = pool.acquire(64)
        assertNotSame(first, second)
        pool.endFrame()
        fences[0].signaled = true
        pool.endFrame()
        assertSame(first, pool.acquire(64))
        assertEquals(1, fences[0].closed)
        assertEquals(0, fences[1].closed)
    }

    @Test
    fun `two uses in one frame get two buffers, and sizes are not mixed`() {
        val first = pool.acquire(64)
        assertNotSame(first, pool.acquire(64))
        pool.endFrame()
        fences[0].signaled = true
        pool.endFrame()
        assertEquals(128, pool.acquire(128).size)
        assertEquals(3, made.size)
    }

    @Test
    fun `frames that draw nothing make no fences`() {
        repeat(10) { pool.endFrame() }
        assertTrue(fences.isEmpty())
    }

    @Test
    fun `a steady frame makes no new buffers`() {
        repeat(1000) {
            pool.acquire(64)
            pool.acquire(128)
            pool.endFrame()
            fences.getOrNull(it - 2)?.signaled = true
        }
        assertTrue(made.size <= 8, "${made.size} buffers")
        assertTrue(made.all { it.closed == 0 })
    }

    @Test
    fun `unused buffers are closed once`() {
        pool.acquire(64)
        pool.endFrame()
        fences[0].signaled = true
        repeat(FrameBufferPool.MAX_IDLE_FRAMES + 5) { pool.endFrame() }
        assertEquals(1, made.single().closed)
    }

    @Test
    fun `closing frees buffers in use, in flight and at rest, and every fence, once`() {
        pool.acquire(64)
        pool.endFrame()
        fences[0].signaled = true
        pool.endFrame()
        pool.acquire(128)
        pool.endFrame()
        pool.acquire(256)
        repeat(2) { pool.close() }
        assertEquals(listOf(64, 128, 256), made.map { it.size })
        assertTrue(made.all { it.closed == 1 })
        assertEquals(2, fences.size)
        assertTrue(fences.all { it.closed == 1 })
    }

    @Test
    fun `closing an unused pool makes nothing`() {
        pool.close()
        assertTrue(made.isEmpty())
        assertTrue(fences.isEmpty())
    }
}
//?}
