package org.polyfrost.polydium.vulkan.compat

import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import java.nio.ByteBuffer

class VkMappedView(private val slice: GpuBufferSlice, private val data: ByteBuffer, private val onClose: Runnable) : GpuBuffer.MappedView {
    fun slice(): GpuBufferSlice = this.slice

    override fun data(): ByteBuffer = this.data

    override fun close() {
        this.onClose.run()
    }
}
