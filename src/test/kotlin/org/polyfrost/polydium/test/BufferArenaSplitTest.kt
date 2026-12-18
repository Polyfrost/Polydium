package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.mesh.Nvidium
import org.polyfrost.polydium.mesh.buffers.IDeviceMappedBuffer
import org.polyfrost.polydium.mesh.buffers.ISparseBuffer
import org.polyfrost.polydium.mesh.buffers.MeshDevice
import org.polyfrost.polydium.mesh.util.BufferArena
import org.polyfrost.polydium.mesh.util.SegmentedManager
import kotlin.random.Random

class BufferArenaSplitTest {
    private class FakeBuffer(private val size: Long) : IDeviceMappedBuffer {
        var deleted = false
        override fun getDeviceAddress() = 0L
        override fun getId() = 0
        override fun getSize() = size
        override fun delete() { deleted = true }
    }

    private object FakeDevice : MeshDevice {
        override fun createDeviceOnlyMappedBuffer(size: Long): IDeviceMappedBuffer = FakeBuffer(size)
        override fun createSparseBuffer(totalSize: Long): ISparseBuffer = throw UnsupportedOperationException()
    }

    @Test
    fun `allocations stay inside one buffer`() {
        Nvidium.SUPPORTS_PERSISTENT_SPARSE_ADDRESSABLE_BUFFER = false
        val vertexSize = 20
        val quads = 1000L
        val arena = BufferArena(FakeDevice, 3, quads * 4 * vertexSize, vertexSize)
        assertEquals(3, arena.buffers.size)
        assertEquals(quads, arena.quadsPerBuffer)

        val random = Random(7)
        val live = ArrayList<Int>()
        var full = 0
        repeat(20_000) {
            if (live.isEmpty() || random.nextInt(3) != 0) {
                val size = random.nextInt(1, 120)
                val addr = arena.allocQuads(size)
                if (addr.toLong() == SegmentedManager.SIZE_LIMIT) {
                    full++
                } else {
                    assertEquals(addr / quads, (addr + size - 1) / quads, "allocation $addr+$size crosses a buffer")
                    assertTrue(addr + size <= 3 * quads)
                    live.add(addr)
                }
            } else {
                arena.free(live.removeAt(random.nextInt(live.size)))
            }
        }
        assertTrue(full > 0, "test never filled the arena")
        live.forEach(arena::free)
        val whole = (0 until 3).map { arena.allocQuads((quads - 1).toInt()) }.sorted()
        assertEquals(listOf(1, 1001, 2001), whole)
    }
}
