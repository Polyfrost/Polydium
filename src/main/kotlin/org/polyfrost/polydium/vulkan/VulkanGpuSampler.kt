package org.polyfrost.polydium.vulkan

import com.mojang.blaze3d.opengl.GlSampler
import com.mojang.blaze3d.textures.AddressMode
import com.mojang.renderpearl.api.textures.FilterMode
import com.mojang.renderpearl.api.textures.GpuSampler
import java.nio.LongBuffer
import java.util.OptionalDouble
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkSamplerCreateInfo

class VulkanGpuSampler(private val device: VulkanDevice, private val addressModeU: AddressMode, private val addressModeV: AddressMode, private val minFilter: FilterMode, private val magFilter: FilterMode, private val maxAnisotropy: Int, private val maxLod: OptionalDouble) : GpuSampler(), Destroyable {
    private val vkSampler: Long
    private var closed = false
    private var glSampler: GlSampler? = null

    init {
        val stack = MemoryStack.stackPush()

        try {
            val createInfo = VkSamplerCreateInfo.calloc(stack).`sType$Default`()
            createInfo.magFilter(VulkanConst.toVk(magFilter))
            createInfo.minFilter(VulkanConst.toVk(minFilter))
            createInfo.mipmapMode(if (maxLod.orElse(1000.0) > 0.25) 1 else 0)
            createInfo.addressModeU(VulkanConst.toVk(addressModeU))
            createInfo.addressModeV(VulkanConst.toVk(addressModeV))
            createInfo.mipLodBias(0.0F)
            createInfo.maxLod(Math.max(0.25F, maxLod.orElse(1000.0).toFloat()))
            createInfo.anisotropyEnable(maxAnisotropy > 1)
            createInfo.maxAnisotropy(maxAnisotropy.toFloat())
            val pointer = stack.callocLong(1)
            VulkanUtils.crashIfFailure(device, VK12.vkCreateSampler(device.vkDevice(), createInfo, null, pointer), "Can't create sampler")
            this.vkSampler = pointer.get(0)
        } finally {
            stack.close()
        }
    }

    override fun destroy() {
        VK12.vkDestroySampler(this.device.vkDevice(), this.vkSampler, null)
    }

    override fun close() {
        if (!this.closed) {
            this.closed = true
            this.glSampler?.close()
            this.device.createCommandEncoder().queueForDestroy(this)
        }
    }

    override fun getAddressModeU(): AddressMode = this.addressModeU

    override fun getAddressModeV(): AddressMode = this.addressModeV

    override fun getMinFilter(): FilterMode = this.minFilter

    override fun getMagFilter(): FilterMode = this.magFilter

    override fun getMaxAnisotropy(): Int = this.maxAnisotropy

    override fun getMaxLod(): OptionalDouble = this.maxLod

    fun vkSampler(): Long = this.vkSampler

    /**
     * Name of an equal sampler for raw OpenGL calls.
     */
    fun glId(): Int {
        val sampler = this.glSampler ?: GlSampler(this.addressModeU, this.addressModeV, this.minFilter, this.magFilter, this.maxAnisotropy, this.maxLod)
        this.glSampler = sampler
        return sampler.id
    }
}
