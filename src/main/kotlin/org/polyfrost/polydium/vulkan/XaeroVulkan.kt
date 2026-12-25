package org.polyfrost.polydium.vulkan

import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.commands.GpuFence
import com.mojang.blaze3d.platform.NativeImage
import com.mojang.renderpearl.api.commands.CommandEncoder
import com.mojang.renderpearl.api.device.GpuDevice
import com.mojang.renderpearl.api.commands.RenderPass
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.api.textures.FilterMode
import com.mojang.renderpearl.api.textures.GpuSampler
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
import java.nio.ByteBuffer
import java.util.OptionalInt
import java.util.WeakHashMap
import net.minecraft.client.renderer.pipeline.RenderPipelines

object XaeroVulkan {
    private val PENDING_DOWNLOADS: MutableMap<GpuBuffer, GpuFence> = WeakHashMap()

    @JvmStatic fun generateMipmaps(texture: GpuTexture) {
        val device = RenderSystem.getDevice()
        val sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)
        for (mip in 1 until texture.mipLevels) {
            val source = device.createTextureView(texture, mip - 1, 1)
            try {
                val target = device.createTextureView(texture, mip, 1)
                try {
                    val pass = device.createCommandEncoder().createRenderPass({ "Xaero mipmap" }, target, OptionalInt.empty())
                    try {
                        pass.setPipeline(RenderPipelines.TRACY_BLIT)
                        RenderSystem.bindDefaultUniforms(pass)
                        pass.bindTexture("InSampler", source, sampler)
                        pass.draw(0, 3)
                    } finally {
                        pass.close()
                    }
                } finally {
                    target.close()
                }
            } finally {
                source.close()
            }
        }
    }

    @JvmStatic fun copyBufferToTexture(buffer: GpuBuffer, texture: GpuTexture, x: Int, y: Int, width: Int, height: Int) {
        VulkanDevice.current().createCommandEncoder().copyBufferToTexture(buffer.slice(), x, y, width, height, texture, x, y, width, height, 0, 0)
    }

    @JvmStatic fun writeToTexture(texture: GpuTexture, colours: ByteBuffer, width: Int, height: Int) {
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, colours, NativeImage.Format.RGBA, 0, 0, 0, 0, width, height)
    }

    @JvmStatic fun downloadToPackBuffer(texture: GpuTexture, packBuffer: GpuBuffer, offset: Long) {
        val encoder = RenderSystem.getDevice().createCommandEncoder()
        encoder.copyTextureToBuffer(texture, packBuffer, offset, {}, 0)
        val previous = PENDING_DOWNLOADS.put(packBuffer, encoder.createFence())
        if (previous != null) previous.close()
    }

    @JvmStatic fun awaitDownload(packBuffer: GpuBuffer) {
        val fence = PENDING_DOWNLOADS.remove(packBuffer)
        if (fence == null) return
        fence.awaitCompletion(Long.MAX_VALUE)
        fence.close()
    }

    @JvmStatic fun submit() {
        VulkanDevice.current().createCommandEncoder().submit()
    }

    @JvmStatic fun finish() {
        val fence = RenderSystem.getDevice().createCommandEncoder().createFence()
        try {
            submit()
            fence.awaitCompletion(Long.MAX_VALUE)
        } finally {
            fence.close()
        }
    }

    @JvmStatic fun downloadToBgra(texture: GpuTexture, out: ByteBuffer) {
        val device = RenderSystem.getDevice()
        val size = texture.getWidth(0) * texture.getHeight(0) * 4
        val buffer = device.createBuffer({ "Xaero export readback" }, GpuBuffer.USAGE_MAP_READ or GpuBuffer.USAGE_COPY_DST, size.toLong())
        try {
            device.createCommandEncoder().copyTextureToBuffer(texture, buffer, 0L, {}, 0)
            finish()
            val view = device.createCommandEncoder().mapBuffer(buffer, true, false)
            try {
                val data = view.data()
                var i = 0
                while (i < size) {
                    out.put(i, data.get(i + 2)).put(i + 1, data.get(i + 1)).put(i + 2, data.get(i)).put(i + 3, data.get(i + 3))
                    i += 4
                }
            } finally {
                view.close()
            }
        } finally {
            buffer.close()
        }
    }

    @JvmStatic fun putColour(buffer: ByteBuffer, pos: Int, colour: Int): ByteBuffer = buffer.put(pos, (colour shr 8).toByte()).put(pos + 1, (colour shr 16).toByte()).put(pos + 2, (colour shr 24).toByte()).put(pos + 3, colour.toByte())

    @JvmStatic fun getColour(buffer: ByteBuffer, pos: Int): Int = ((((buffer.get(pos + 2).toInt() and 0xFF) shl 24) or ((buffer.get(pos + 1).toInt() and 0xFF) shl 16)) or ((buffer.get(pos).toInt() and 0xFF) shl 8)) or (buffer.get(pos + 3).toInt() and 0xFF)

    @JvmStatic fun cacheVersion(version: Int): Int = if (VulkanActive.active) (cacheMajor() shl 16) or cacheMinor(version and 0xFFFF) else version

    @JvmStatic fun cacheMajor(): Int = if (VulkanActive.active) 3 else 2

    @JvmStatic fun cacheMinor(minor: Int): Int = if (VulkanActive.active) Math.max(minor, 25) else minor

    @JvmStatic fun ignoreCache(majorSaveVersion: Int): Boolean = VulkanActive.active && majorSaveVersion < 3
}
