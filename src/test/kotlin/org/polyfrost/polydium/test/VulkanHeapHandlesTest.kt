package org.polyfrost.polydium.test

//? if >= 1.21.11 {
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.VulkanHeapHandles

class VulkanHeapHandlesTest {

    @Test
    fun `only closing a handle the heap holds counts, and again after it is reused`() {
        val start = VulkanHeapHandles.closes()
        VulkanHeapHandles.written(0x10, 0x20)

        VulkanHeapHandles.closed(0x30)
        VulkanHeapHandles.closed(0)
        assertEquals(start, VulkanHeapHandles.closes())

        VulkanHeapHandles.closed(0x10)
        VulkanHeapHandles.closed(0x20)
        assertEquals(start + 2, VulkanHeapHandles.closes())

        VulkanHeapHandles.closed(0x10)
        assertEquals(start + 2, VulkanHeapHandles.closes())

        VulkanHeapHandles.written(0x10, 0)
        VulkanHeapHandles.closed(0x10)
        assertEquals(start + 3, VulkanHeapHandles.closes())
    }
}
//?}
