package org.polyfrost.polydium.vulkan.compat

import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import java.nio.ByteBuffer

interface TransientMemory {
    fun allocateCpu(size: Long, alignment: Long): ByteBuffer = this.allocateCpu(size, alignment, size, 1L)

    fun allocateCpu(size: Long, alignment: Long, minimumAllocation: Long, elementSize: Long): ByteBuffer

    fun allocateStaging(size: Long, alignment: Long, usage: Int): VkMappedView = this.allocateStaging(size, alignment, usage, size, 1L)

    fun allocateStaging(
        size: Long, alignment: Long, usage: Int, minimumAllocation: Long, elementSize: Long
    ): VkMappedView

    fun allocateGpu(size: Long, alignment: Long, usage: Int): GpuBufferSlice = this.allocateGpu(size, alignment, usage, size, 1L)

    fun allocateGpu(size: Long, alignment: Long, usage: Int, minimumAllocation: Long, elementSize: Long): GpuBufferSlice

    fun allocateGpuMapped(size: Long, alignment: Long, usage: Int): VkMappedView = this.allocateGpuMapped(size, alignment, usage, size, 1L)

    fun allocateGpuMapped(
        size: Long, alignment: Long, usage: Int, minimumAllocation: Long, elementSize: Long
    ): VkMappedView

    fun uploadStaging(data: ByteBuffer, alignment: Long, usage: Int): GpuBufferSlice = this.uploadStaging(data, alignment, usage, data.remaining().toLong(), 1L)

    fun uploadStaging(
        data: ByteBuffer, alignment: Long, usage: Int, minimumAllocation: Long, elementSize: Long
    ): GpuBufferSlice {
        return this.uploadStaging(listOf(data), alignment, usage, minimumAllocation, elementSize)
    }

    fun uploadStaging(data: List<ByteBuffer>, alignment: Long, usage: Int): GpuBufferSlice {
        var totalSize = 0L

        for (buffer in data) {
            totalSize += buffer.remaining()
        }

        return this.uploadStaging(data, alignment, usage, totalSize, 1L)
    }

    fun uploadStaging(
        data: List<ByteBuffer>, alignment: Long, usage: Int, minimumAllocation: Long, elementSize: Long
    ): GpuBufferSlice

    fun uploadGpu(data: ByteBuffer, alignment: Long, usage: Int): GpuBufferSlice = this.uploadGpu(data, alignment, usage, data.remaining().toLong(), 1L)

    fun uploadGpu(
        data: ByteBuffer, alignment: Long, usage: Int, minimumAllocation: Long, elementSize: Long
    ): GpuBufferSlice {
        return this.uploadGpu(listOf(data), alignment, usage, minimumAllocation, elementSize)
    }

    fun uploadGpu(data: List<ByteBuffer>, alignment: Long, usage: Int): GpuBufferSlice {
        var totalSize = 0L

        for (buffer in data) {
            totalSize += buffer.remaining()
        }

        return this.uploadGpu(data, alignment, usage, totalSize, 1L)
    }

    fun uploadGpu(
        data: List<ByteBuffer>, alignment: Long, usage: Int, minimumAllocation: Long, elementSize: Long
    ): GpuBufferSlice

    fun multiUploadStaging(data: List<ByteBuffer>, alignment: Long, usage: Int): List<GpuBufferSlice>

    fun multiUploadGpu(data: List<ByteBuffer>, alignment: Long, usage: Int): List<GpuBufferSlice>
}
