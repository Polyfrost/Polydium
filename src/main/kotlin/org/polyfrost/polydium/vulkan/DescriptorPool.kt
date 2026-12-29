package org.polyfrost.polydium.vulkan

import java.nio.LongBuffer
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkDescriptorPoolCreateInfo
import org.lwjgl.vulkan.VkDescriptorPoolSize
import org.lwjgl.vulkan.VkDescriptorSetAllocateInfo

// Ported from 26.4-snapshot-1. Only used when VK_KHR_push_descriptor is unavailable
class DescriptorPool(private val device: VulkanDevice) : Destroyable {
    private val poolHandle: Long

    init {
        val stack = MemoryStack.stackPush()
        try {
            val sizes = VkDescriptorPoolSize.calloc(3, stack)
            sizes.get(0).type(6).descriptorCount(4096)
            sizes.get(1).type(1).descriptorCount(4096)
            sizes.get(2).type(4).descriptorCount(128)
            val createInfo = VkDescriptorPoolCreateInfo.calloc(stack).`sType$Default`().maxSets(1024).pPoolSizes(sizes)
            val pointer = stack.callocLong(1)
            VulkanUtils.crashIfFailure(device, VK12.vkCreateDescriptorPool(device.vkDevice(), createInfo, null, pointer), "Failed to allocate descriptor pool")
            this.poolHandle = pointer.get(0)
        } finally {
            stack.close()
        }
    }

    override fun destroy() {
        VK12.vkDestroyDescriptorPool(this.device.vkDevice(), this.poolHandle, null)
    }

    fun reset() {
        VulkanUtils.crashIfFailure(this.device, VK12.vkResetDescriptorPool(this.device.vkDevice(), this.poolHandle, 0), "Failed to reset descriptor pool")
    }

    // 0 when the pool is exhausted or fragmented
    fun allocateSet(setLayout: Long): Long {
        val stack = MemoryStack.stackPush()
        try {
            val allocateInfo = VkDescriptorSetAllocateInfo.calloc(stack).`sType$Default`()
                .descriptorPool(this.poolHandle)
                .pSetLayouts(stack.longs(setLayout))
            val pointer = stack.callocLong(1)
            val result = VK12.vkAllocateDescriptorSets(this.device.vkDevice(), allocateInfo, pointer)
            if (result == VK12.VK_ERROR_OUT_OF_POOL_MEMORY || result == VK12.VK_ERROR_FRAGMENTED_POOL) {
                return 0L
            }

            VulkanUtils.crashIfFailure(this.device, result, "Failed to allocate descriptor set")
            return pointer.get(0)
        } finally {
            stack.close()
        }
    }
}
