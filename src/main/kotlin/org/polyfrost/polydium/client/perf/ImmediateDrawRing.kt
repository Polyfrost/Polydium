package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 && < 26.2 {
/*import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.renderer.MappableRingBuffer
import org.polyfrost.polydium.vulkan.VulkanActive
import org.polyfrost.polydium.vulkan.VulkanDevice
import org.polyfrost.polydium.vulkan.compat.DeviceType

import java.nio.ByteBuffer

object ImmediateDrawRing {
    private const val USAGE = (GpuBuffer.USAGE_MAP_WRITE or GpuBuffer.USAGE_VERTEX) or GpuBuffer.USAGE_INDEX
    private const val MIN_SIZE = 4 shl 20
    private const val MAX_SIZE = 32 shl 20
    private const val SHRINK_FRAMES = 600

    private var ring: MappableRingBuffer? = null
    private var active: GpuBuffer? = null
    private var size = MIN_SIZE
    private var cursor = 0
    private var demand = 0L
    private var peakDemand = 0L
    private var peakFrames = 0
    private var vertexOffset = 0
    private var discrete = false

    @JvmStatic fun setVertexOffset(offset: Int) {
        vertexOffset = offset
    }

    @JvmStatic fun vertexOffset(): Long = vertexOffset.toLong()

    @JvmStatic fun holds(buffer: GpuBuffer?): Boolean = buffer != null && buffer === active

    @JvmStatic fun upload(src: ByteBuffer, align: Int): Int {
        val length = src.remaining()
        if (length + align <= MAX_SIZE) {
            demand += length + align
        }
        val offset = (cursor + align - 1) / align * align
        if (offset.toLong() + length > size) {
            return -1
        }
        val ring = ring ?: MappableRingBuffer({ "Polydium immediate draw ring" }, USAGE, size).also {
            ring = it
            discrete = VulkanActive.active && VulkanDevice.current().getDeviceInfo().type == DeviceType.DISCRETE
        }
        val active = ring.currentBuffer()
        this.active = active
        val data = PersistentRingBuffers.persistentData(ring, active)
        if (data != null) {
            write(data, offset, src, length)
        } else {
            val view = RenderSystem.getDevice().createCommandEncoder().mapBuffer(active.slice(offset.toLong(), length.toLong()), false, true)
            try {
                write(view.data(), 0, src, length)
            } finally {
                view.close()
            }
        }
        cursor = offset + length
        return offset
    }

    private fun write(target: ByteBuffer, offset: Int, src: ByteBuffer, length: Int) {
        if (!discrete || length < VertexCopies.MIN_MEASURED_BYTES || VertexCopies.stagesUploads()) {
            target.put(offset, src, src.position(), length)
            return
        }
        val start = System.nanoTime()
        target.put(offset, src, src.position(), length)
        VertexCopies.measureDirectWrite(length.toLong(), System.nanoTime() - start)
    }

    @JvmStatic fun buffer(): GpuBuffer? = active

    @JvmStatic fun endFrame() {
        active = null
        if (cursor > 0) {
            ring?.rotate()
            cursor = 0
        }
        if (demand > size && size < MAX_SIZE) {
            size = Math.min(MAX_SIZE.toLong(), java.lang.Long.highestOneBit(demand - 1) shl 1).toInt()
            close()
            peakDemand = 0L
            peakFrames = 0
        }
        peakDemand = Math.max(peakDemand, demand)
        if (++peakFrames >= SHRINK_FRAMES) {
            if (size > MIN_SIZE && peakDemand <= size / 4) {
                size = Math.max(MIN_SIZE.toLong(), java.lang.Long.highestOneBit(Math.max(peakDemand, 2L) - 1) shl 1).toInt()
                close()
            }
            peakDemand = 0L
            peakFrames = 0
        }
        demand = 0L
    }

    @JvmStatic fun close() {
        val closing = ring
        if (closing != null) {
            PersistentRingBuffers.release(closing)
            closing.close()
            ring = null
        }
        active = null
        cursor = 0
    }
}
*///?}
