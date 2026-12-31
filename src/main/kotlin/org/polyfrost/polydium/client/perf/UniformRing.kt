package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 {
import com.mojang.renderpearl.api.buffers.GpuBuffer
//? if >= 26.2 {
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import com.mojang.renderpearl.api.commands.GpuFence
import com.mojang.renderpearl.backend.opengl.GlBuffer
import com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer
//?} else
/*import com.mojang.blaze3d.systems.RenderSystem*/
import net.minecraft.client.renderer.MappableRingBuffer

import java.nio.ByteBuffer

object UniformRing {
    @JvmStatic fun write(ring: MappableRingBuffer, src: ByteBuffer): GpuBuffer? {
        ring.rotate()
        //? if >= 26.2 {
        val fence = ring.fences[ring.current]
        if (fence != null && !fence.awaitCompletion(0L))
            return null
        //?}
        val target = ring.currentBuffer()
        //? if >= 26.2 {
        if (target is VulkanGpuBuffer.Direct || target is GlBuffer.Direct) {
            val data = PersistentRingBuffers.persistentData(ring, target)
            if (data != null) {
                data.put(0, src, src.position(), src.remaining())
                return target
            }
        }
        if (GlSubData.applies(target)) {
            GlSubData.write(target, 0L, src)
            return target
        }
        val view = target.map(false, true)
        try {
            view.data().put(0, src, src.position(), src.remaining())
        } finally {
            view.close()
        }
        //?} else {
        /*val view = RenderSystem.getDevice().createCommandEncoder().mapBuffer(target, false, true)
        try {
            view.data().put(0, src, src.position(), src.remaining())
        } finally {
            view.close()
        }
        *///?}
        return target
    }
}
//?}
