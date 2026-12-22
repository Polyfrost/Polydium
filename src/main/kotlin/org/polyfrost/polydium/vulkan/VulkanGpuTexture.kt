package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.client.perf.VmaPolicy
import org.polyfrost.polydium.vulkan.compat.GpuFormat
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.blaze3d.textures.TextureFormat
import java.nio.LongBuffer
import org.lwjgl.PointerBuffer
import org.lwjgl.system.MemoryStack
import org.lwjgl.util.vma.Vma
import org.lwjgl.util.vma.VmaAllocationCreateInfo
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkImageCreateInfo
import org.lwjgl.vulkan.VkImageMemoryBarrier
import org.lwjgl.vulkan.VkImageSubresourceRange
import org.lwjgl.vulkan.VkImageMemoryBarrier.Buffer

class VulkanGpuTexture : GpuTexture, Destroyable {
    private val device: VulkanDevice
    private val vkImage: Long
    private val vmaAllocation: Long
    private var closed = false
    private var views = 0
    private val gpuFormat: GpuFormat

    constructor(
        device: VulkanDevice,
        usage: Int,
        label: String,
        textureFormat: TextureFormat,
        width: Int,
        height: Int,
        depthOrLayers: Int,
        mipLevels: Int
    ) : this(device, usage, label, textureFormat, VulkanConst.toGpuFormat(textureFormat), width, height, depthOrLayers, mipLevels) {
    }

    constructor(
        device: VulkanDevice,
        usage: Int,
        label: String,
        format: GpuFormat,
        width: Int,
        height: Int,
        depthOrLayers: Int,
        mipLevels: Int
    ) : this(device, usage, label, if (format.hasColorAspect()) TextureFormat.RGBA8 else TextureFormat.DEPTH32, format, width, height, depthOrLayers, mipLevels) {
    }

    private constructor(
        device: VulkanDevice,
        usage: Int,
        label: String,
        textureFormat: TextureFormat,
        format: GpuFormat,
        width: Int,
        height: Int,
        depthOrLayers: Int,
        mipLevels: Int
    ) : super(usage, label, textureFormat, width, height, depthOrLayers, mipLevels) {
        this.device = device
        this.gpuFormat = format
        val stack = MemoryStack.stackPush()

        try {
            val imageCreateInfo = VkImageCreateInfo.calloc(stack).`sType$Default`()
            imageCreateInfo.imageType(1)
            imageCreateInfo.extent().set(width, height, 1)
            imageCreateInfo.mipLevels(mipLevels)
            imageCreateInfo.arrayLayers(depthOrLayers)
            imageCreateInfo.format(VulkanConst.toVk(format))
            imageCreateInfo.tiling(0)
            imageCreateInfo.initialLayout(0)
            imageCreateInfo.usage(VulkanConst.textureUsageToVk(usage, format))
            imageCreateInfo.sharingMode(0)
            imageCreateInfo.samples(1)
            imageCreateInfo.flags(if (VulkanUtils.hasAnyBit(usage, 16)) 16 else 0)
            val allocationCreateInfo = VmaAllocationCreateInfo.calloc(stack)
            allocationCreateInfo.usage(8)
            val imageHandlePtr = stack.callocLong(1)
            val allocationHandlePtr = stack.callocPointer(1)
            val imageBytes = VmaPolicy.imageBytes(format.blockSize(), width, height, depthOrLayers, mipLevels)
            val result = VmaPolicy.create(device.vma(), imageBytes, 0) { flags ->
                allocationCreateInfo.flags(flags)
                Vma.vmaCreateImage(device.vma(), imageCreateInfo, allocationCreateInfo, imageHandlePtr, allocationHandlePtr, null)
            }
            VulkanUtils.crashIfFailure(device, result, "Failed to create image")
            this.vkImage = imageHandlePtr.get(0)
            this.vmaAllocation = allocationHandlePtr.get(0)
            val barrier = VkImageMemoryBarrier.calloc(1, stack).`sType$Default`()
            barrier.oldLayout(0)
            barrier.newLayout(1)
            barrier.srcAccessMask(0)
            barrier.dstAccessMask(98304)
            barrier.srcQueueFamilyIndex(-1)
            barrier.dstQueueFamilyIndex(-1)
            barrier.image(this.vkImage)
            val subresourceRange = barrier.subresourceRange()
            subresourceRange.aspectMask(if (format.hasColorAspect()) 1 else 2)
            subresourceRange.baseMipLevel(0)
            subresourceRange.levelCount(this.mipLevels)
            subresourceRange.baseArrayLayer(0)
            subresourceRange.layerCount(depthOrLayers)
            VK12.vkCmdPipelineBarrier(device.createCommandEncoder().objectInitCommandBuffer(), 1, 8192, 0, null, null, barrier)
            device.instance().debug().setObjectName(device.vkDevice(), 10, this.vkImage, label)
        } finally {
            stack.close()
        }

        this.addViews()
    }

    override fun destroy() {
        Vma.vmaDestroyImage(this.device.vma(), this.vkImage, this.vmaAllocation)
    }

    override fun close() {
        if (!this.closed) {
            this.closed = true
            this.removeViews()
        }
    }

    override fun isClosed(): Boolean = this.closed

    fun views(): Int = this.views

    fun addViews() {
        this.views++
    }

    fun removeViews() {
        this.views--
        if (this.views < 0) {
            throw IllegalStateException("Too many views removed from texture")
        } else {
            if (this.closed && this.views == 0) {
                this.device.createCommandEncoder().queueForDestroy(this)
            }
        }
    }

    fun gpuFormat(): GpuFormat = this.gpuFormat

    fun vkImage(): Long = this.vkImage
}
