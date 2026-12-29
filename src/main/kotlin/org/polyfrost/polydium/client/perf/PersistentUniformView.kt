package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 && < 26.2 {
/*import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import com.mojang.renderpearl.backend.opengl.GlBuffer
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin
import org.polyfrost.polydium.vulkan.VulkanGpuBuffer

import java.nio.ByteBuffer
import java.nio.ByteOrder

class PersistentUniformView : GpuBuffer.MappedView {
    private var buffer: GpuBuffer? = null
    private var offset = 0L
    private var length = 0L
    private var data: ByteBuffer? = null

    fun over(buffer: GpuBuffer, persistent: ByteBuffer, slice: GpuBufferSlice): PersistentUniformView {
        this.buffer = buffer
        this.offset = slice.offset()
        this.length = slice.length()
        this.data = persistent.slice(this.offset.toInt(), this.length.toInt()).order(ByteOrder.nativeOrder())
        return this
    }

    // a view is handed out only after it was pointed at a mapped slice
    override fun data(): ByteBuffer = this.data.uncheckedCast()

    override fun close() {
        val glBuffer = this.buffer as? GlBuffer
        if (!FLUSH_EXPLICIT || glBuffer == null || glBuffer is VulkanGpuBuffer) {
            return
        }
        glBuffer.dsa.flushMappedBufferRange(glBuffer.handle, this.offset, this.length, glBuffer.usage())
    }

    companion object {
        private val FLUSH_EXPLICIT = PolydiumMixinPlugin.isDisabled("org.polyfrost.polydium.mixin.client.perf.opengl.MixinGlBufferMapFlags")
    }
}
*///?}
