package org.polyfrost.polydium.vulkan.sodium

import org.polyfrost.polydium.client.perf.uncheckedCast

import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.commands.CommandEncoder
import com.mojang.blaze3d.systems.RenderSystem
import net.caffeinemc.mods.sodium.client.gl.array.GlVertexArray
import net.caffeinemc.mods.sodium.client.gl.buffer.GlBuffer
import net.caffeinemc.mods.sodium.client.gl.buffer.GlBufferMapFlags
import net.caffeinemc.mods.sodium.client.gl.buffer.GlBufferMapping
import net.caffeinemc.mods.sodium.client.gl.buffer.GlBufferStorageFlags
import net.caffeinemc.mods.sodium.client.gl.buffer.GlBufferTarget
import net.caffeinemc.mods.sodium.client.gl.buffer.GlBufferUsage
import net.caffeinemc.mods.sodium.client.gl.buffer.GlImmutableBuffer
import net.caffeinemc.mods.sodium.client.gl.buffer.GlMutableBuffer
import net.caffeinemc.mods.sodium.client.gl.device.CommandList
import net.caffeinemc.mods.sodium.client.gl.device.DrawCommandList
import net.caffeinemc.mods.sodium.client.gl.sync.GlFence
import net.caffeinemc.mods.sodium.client.gl.tessellation.GlPrimitiveType
import net.caffeinemc.mods.sodium.client.gl.tessellation.GlTessellation
import net.caffeinemc.mods.sodium.client.gl.tessellation.TessellationBinding
import net.caffeinemc.mods.sodium.client.gl.util.EnumBitField
import org.lwjgl.system.MemoryUtil

import java.nio.ByteBuffer

class VkCommandList : CommandList {
    override fun createMutableBuffer(): GlMutableBuffer = GlMutableBuffer()

    override fun allocateStorage(buffer: GlMutableBuffer, bufferSize: Long, usage: GlBufferUsage) {
        release(buffer)
        if (bufferSize > 0) {
            buffer.uncheckedCast<VkBacked>().`polydium$gpu`(RenderSystem.getDevice().createBuffer({ "Sodium buffer" }, USAGE, bufferSize))
        }
        buffer.size = bufferSize
    }

    override fun uploadData(glBuffer: GlMutableBuffer, byteBuffer: ByteBuffer, usage: GlBufferUsage) {
        this.allocateStorage(glBuffer, byteBuffer.remaining().toLong(), usage)
        if (byteBuffer.hasRemaining()) {
            encoder().writeToBuffer(gpu(glBuffer).slice(), byteBuffer)
        }
    }

    override fun uploadDataToOffset(buffer: GlMutableBuffer, offset: Int, pointer: Long, size: Int) {
        encoder().writeToBuffer(gpu(buffer).slice(offset.toLong(), size.toLong()), MemoryUtil.memByteBuffer(pointer, size))
    }

    override fun copyBufferSubData(src: GlBuffer, dst: GlBuffer, readOffset: Long, writeOffset: Long, bytes: Long) {
        encoder().copyToBuffer(gpu(src).slice(readOffset, bytes), gpu(dst).slice(writeOffset, bytes))
    }

    override fun deleteBuffer(buffer: GlBuffer) {
        release(buffer)
        buffer.invalidateHandle()
    }

    override fun mapBuffer(buffer: GlBuffer, offset: Long, length: Long, flags: EnumBitField<GlBufferMapFlags>): GlBufferMapping {
        if (offset != 0L || flags.contains(GlBufferMapFlags.READ)) {
            throw UnsupportedOperationException("Only whole-buffer write mappings are supported on Vulkan")
        }
        val mapping = GlBufferMapping(buffer, MemoryUtil.memAlloc(Math.toIntExact(length)))
        buffer.activeMapping = mapping
        return mapping
    }

    override fun unmap(map: GlBufferMapping) {
        val data = map.memoryBuffer
        val buffer = map.bufferObject
        try {
            encoder().writeToBuffer(gpu(buffer).slice(0L, data.remaining().toLong()), data)
        } finally {
            MemoryUtil.memFree(data)
            buffer.activeMapping = null
            map.dispose()
        }
    }

    override fun flush() {
    }

    override fun deleteTessellation(tessellation: GlTessellation) {
    }

    override fun createImmutableBuffer(bufferSize: Long, flags: EnumBitField<GlBufferStorageFlags>): GlImmutableBuffer {
        throw glOnly()
    }

    override fun createTessellation(primitiveType: GlPrimitiveType, bindings: Array<TessellationBinding>): GlTessellation {
        throw glOnly()
    }

    override fun bindVertexArray(array: GlVertexArray) {
        throw glOnly()
    }

    override fun bindBuffer(target: GlBufferTarget, buffer: GlBuffer) {
        throw glOnly()
    }

    override fun unbindVertexArray() {
        throw glOnly()
    }

    override fun deleteVertexArray(vertexArray: GlVertexArray) {
        throw glOnly()
    }

    override fun beginTessellating(tessellation: GlTessellation): DrawCommandList {
        throw glOnly()
    }

    override fun flushMappedRange(map: GlBufferMapping, offset: Int, length: Int) {
        throw glOnly()
    }

    override fun createFence(): GlFence {
        throw glOnly()
    }

    private fun encoder(): CommandEncoder = RenderSystem.getDevice().createCommandEncoder()

    private fun release(buffer: GlBuffer) {
        val old = buffer.uncheckedCast<VkBacked>().`polydium$gpu`()
        if (old != null) {
            old.close()
            buffer.uncheckedCast<VkBacked>().`polydium$gpu`(null)
        }
    }

    private fun glOnly(): UnsupportedOperationException = UnsupportedOperationException("OpenGL-only Sodium device call reached on the Vulkan backend")

    companion object {
        @JvmField val INSTANCE = VkCommandList()
        private const val USAGE = (((GpuBuffer.USAGE_VERTEX or GpuBuffer.USAGE_INDEX) or GpuBuffer.USAGE_UNIFORM) or GpuBuffer.USAGE_COPY_SRC) or GpuBuffer.USAGE_COPY_DST
    }
}
