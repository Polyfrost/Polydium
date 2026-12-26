package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.client.perf.uncheckedCast

import com.mojang.renderpearl.api.textures.GpuTextureView
import java.nio.LongBuffer
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkImageSubresourceRange
import org.lwjgl.vulkan.VkImageViewCreateInfo
import org.polyfrost.polydium.client.perf.VulkanHeapHandles

class VulkanGpuTextureView(private val device: VulkanDevice, texture: VulkanGpuTexture, baseMipLevel: Int, mipLevels: Int) : GpuTextureView(texture, baseMipLevel, mipLevels), Destroyable {
    private val vkImageView: Long
    private var closed = false

    init {
        val stack = MemoryStack.stackPush()

        try {
            val isCubemap = (texture.usage() and 16) != 0
            val imageViewCreateInfo = VkImageViewCreateInfo.calloc(stack).`sType$Default`()
            imageViewCreateInfo.image(texture.vkImage())
            imageViewCreateInfo.viewType(if (isCubemap) 3 else 1)
            imageViewCreateInfo.format(VulkanConst.toVk(texture.gpuFormat()))
            val subresourceRange = imageViewCreateInfo.subresourceRange()
            subresourceRange.aspectMask(if (texture.format.hasColorAspect()) 1 else 2)
            subresourceRange.baseMipLevel(baseMipLevel)
            subresourceRange.levelCount(mipLevels)
            subresourceRange.baseArrayLayer(0)
            subresourceRange.layerCount(if (isCubemap) 6 else 1)
            val handlePtr = stack.callocLong(1)
            VulkanUtils.crashIfFailure(device, VK12.vkCreateImageView(device.vkDevice(), imageViewCreateInfo, null, handlePtr), "Failed to create VkImageView")
            this.vkImageView = handlePtr.get(0)
            device.instance().debug().setObjectName(device.vkDevice(), 14, this.vkImageView, texture.label)
        } finally {
            stack.close()
        }

        texture.addViews()
    }

    override fun destroy() {
        VK12.vkDestroyImageView(this.device.vkDevice(), this.vkImageView, null)
    }

    override fun close() {
        if (!this.closed) {
            this.closed = true
            VulkanHeapHandles.closed(this.vkImageView)
            this.device.createCommandEncoder().queueForDestroy(this)
            this.texture().removeViews()
        }
    }

    override fun isClosed(): Boolean = this.closed

    override fun texture(): VulkanGpuTexture = super.texture().uncheckedCast<VulkanGpuTexture>()

    fun vkImageView(): Long = this.vkImageView
}
