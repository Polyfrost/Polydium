package org.polyfrost.polydium.vulkan

import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.commands.GpuFence
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.blaze3d.textures.TextureFormat
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap
import org.joml.Vector4f

object UniversalCraftVulkan {
    private const val GL_ALREADY_SIGNALED = 0x911A
    private const val GL_TIMEOUT_EXPIRED = 0x911B

    private val FENCES = Long2ObjectOpenHashMap<GpuFence>()
    private var nextFence = 1L

    @JvmStatic fun isZZeroToOne(): Boolean = VulkanActive.zZeroToOne()

    @JvmStatic fun maxTextureSize(): Int = RenderSystem.getDevice().maxTextureSize

    @JvmStatic fun textureFormat(glInternalFormat: Int): TextureFormat {
        return when (glInternalFormat) {
            0x8058 -> TextureFormat.RGBA8
            0x8229 -> TextureFormat.RED8
            0x8231 -> TextureFormat.RED8I
            0x81A7, 0x8CAC -> TextureFormat.DEPTH32
            else -> throw UnsupportedOperationException("UniversalCraft texture format 0x${Integer.toHexString(glInternalFormat)} has no Vulkan mapping on 26.1")
        }
    }

    @JvmStatic fun clearColor(texture: GpuTexture, red: Float, green: Float, blue: Float, alpha: Float) {
        VulkanDevice.current().createCommandEncoder().clearColorTexture(texture, Vector4f(red, green, blue, alpha))
    }

    @JvmStatic fun clearDepth(texture: GpuTexture, depth: Double) {
        VulkanDevice.current().createCommandEncoder().clearDepthTexture(texture, depth)
    }

    @Suppress("LongParameterList") // UniversalCraft's own signature
    @JvmStatic fun copyBufferToTexture(
        source: GpuBuffer, sourceOffset: Long, sourceSize: Long, sourceX: Int, sourceY: Int, sourceWidth: Int, sourceHeight: Int,
        destination: GpuTexture, destinationX: Int, destinationY: Int, copyWidth: Int, copyHeight: Int, mipLevel: Int, arrayLayer: Int
    ) {
        VulkanDevice.current().createCommandEncoder().copyBufferToTexture(
            source.slice(sourceOffset, sourceSize), sourceX, sourceY, sourceWidth, sourceHeight,
            destination, destinationX, destinationY, copyWidth, copyHeight, mipLevel, arrayLayer)
    }

    @JvmStatic fun copyTextureToTexture(
        source: GpuTexture, sourceX: Int, sourceY: Int, mipLevel: Int, destination: GpuTexture, destinationX: Int, destinationY: Int, width: Int, height: Int
    ) {
        VulkanDevice.current().createCommandEncoder().copyTextureToTexture(source, destination, mipLevel, destinationX, destinationY, sourceX, sourceY, width, height)
    }

    @JvmStatic fun copyTextureToBuffer(
        source: GpuTexture, sourceX: Int, sourceY: Int, destination: GpuBuffer, destinationOffset: Long, texelSize: Int,
        destinationX: Int, destinationY: Int, destinationWidth: Int, copyWidth: Int, copyHeight: Int, mipLevel: Int
    ) {
        val encoder = VulkanDevice.current().createCommandEncoder()
        val offset = destinationOffset + (destinationY.toLong() * destinationWidth + destinationX) * texelSize
        if (destinationWidth == copyWidth || copyHeight == 1) {
            encoder.copyTextureToBuffer(source, destination, offset, {
            }, mipLevel, sourceX, sourceY, copyWidth, copyHeight)
            return
        }
        for (row in 0 until copyHeight)
            encoder.copyTextureToBuffer(source, destination, offset + row.toLong() * destinationWidth * texelSize, {
            }, mipLevel, sourceX, sourceY + row, copyWidth, 1)
    }

    @JvmStatic fun fenceCreate(): Long {
        val id = nextFence++
        FENCES.put(id, VulkanDevice.current().createCommandEncoder().createFence())
        return id
    }

    @JvmStatic fun fenceWait(id: Long, timeoutNs: Long): Int {
        val fence = FENCES[id]
        return if (fence == null || fence.awaitCompletion(timeoutNs)) GL_ALREADY_SIGNALED else GL_TIMEOUT_EXPIRED
    }

    @JvmStatic fun fenceDelete(id: Long) {
        val fence = FENCES.remove(id)
        if (fence != null) fence.close()
    }
}
