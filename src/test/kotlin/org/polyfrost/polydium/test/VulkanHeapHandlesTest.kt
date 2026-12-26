package org.polyfrost.polydium.test

//? if >= 1.21.11 {
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.VulkanHeapHandles

class VulkanHeapHandlesTest {
    private class Frame {
        private val written = HashMap<Int, Long>()
        private var closes = VulkanHeapHandles.forgetStale(written, 0)

        fun begin() {
            closes = VulkanHeapHandles.forgetStale(written, closes)
        }

        fun queues(slot: Int, view: Long): Boolean {
            if (written[slot] == view) return false
            written[slot] = view
            VulkanHeapHandles.written(view, 0)
            return true
        }
    }

    @Test
    fun `a reused handle is written again by every frame that held it`() {
        val frames = List(2) { Frame() }
        for (frame in frames) {
            assertEquals(listOf(true, true), listOf(frame.queues(0, 0x10), frame.queues(1, 0x20)))
        }

        VulkanHeapHandles.closed(0x30)
        for (frame in frames) {
            frame.begin()
            assertEquals(listOf(false, false), listOf(frame.queues(0, 0x10), frame.queues(1, 0x20)))
        }

        VulkanHeapHandles.closed(0x10)
        frames[0].begin()
        assertEquals(listOf(true, true), listOf(frames[0].queues(0, 0x10), frames[0].queues(1, 0x20)))

        VulkanHeapHandles.closed(0x20)
        for (frame in frames) {
            frame.begin()
            assertEquals(listOf(true, true), listOf(frame.queues(0, 0x10), frame.queues(1, 0x20)))
        }
    }

    @Test
    fun `a sampler close is noticed too`() {
        val written = hashMapOf(0 to 0x40L)
        val closes = VulkanHeapHandles.forgetStale(HashMap<Int, Long>(), 0)
        VulkanHeapHandles.written(0, 0x40)
        VulkanHeapHandles.closed(0x40)
        VulkanHeapHandles.forgetStale(written, closes)
        assertEquals(emptyMap<Int, Long>(), written)
    }
}
//?}
