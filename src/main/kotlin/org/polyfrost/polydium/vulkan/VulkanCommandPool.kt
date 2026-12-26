package org.polyfrost.polydium.vulkan

import java.nio.LongBuffer
import org.lwjgl.PointerBuffer
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkCommandBufferAllocateInfo
import org.lwjgl.vulkan.VkCommandPoolCreateInfo

class VulkanCommandPool(private val device: VulkanDevice, queue: VulkanQueue) : Destroyable {
    private val commandPool: Long
    private var allocatedBuffers: PointerBuffer

    init {
        val stack = MemoryStack.stackPush()

        try {
            val commandPoolCreateInfo = VkCommandPoolCreateInfo.calloc(stack).`sType$Default`()
            commandPoolCreateInfo.flags(1)
            commandPoolCreateInfo.queueFamilyIndex(queue.queueFamilyIndex)
            val commandPoolHandlePtr = stack.callocLong(1)
            VulkanUtils.crashIfFailure(
                device, VK12.vkCreateCommandPool(device.vkDevice(), commandPoolCreateInfo, null, commandPoolHandlePtr), "Failed to create VkCommandPool"
            )
            this.commandPool = commandPoolHandlePtr.get(0)
        } finally {
            stack.close()
        }

        this.allocatedBuffers = MemoryUtil.memAllocPointer(512)
        this.allocatedBuffers.limit(0)
    }

    override fun destroy() {
        this.release()
        this.allocatedBuffers.free()
        VK12.vkDestroyCommandPool(this.device.vkDevice(), this.commandPool, null)
    }

    fun release() {
        this.allocatedBuffers.rewind()
        if (this.allocatedBuffers.hasRemaining()) {
            VK12.vkFreeCommandBuffers(this.device.vkDevice(), this.commandPool, this.allocatedBuffers)
            this.allocatedBuffers.clear()
            MemoryUtil.memSet(this.allocatedBuffers, 0)
        }

        VK12.vkResetCommandPool(this.device.vkDevice(), this.commandPool, 1)
        this.allocatedBuffers.limit(0)
    }

    fun reset() {
        VK12.vkResetCommandPool(this.device.vkDevice(), this.commandPool, 0)
        this.allocatedBuffers.rewind()
    }

    private fun allocateMoreBuffers() {
        val stack = MemoryStack.stackPush()

        try {
            if (this.allocatedBuffers.capacity() - this.allocatedBuffers.limit() < 32) {
                val newBuffer = MemoryUtil.memRealloc(this.allocatedBuffers, this.allocatedBuffers.capacity() + 512)
                newBuffer.limit(this.allocatedBuffers.limit())
                this.allocatedBuffers = newBuffer
            }

            val allocateInfo = VkCommandBufferAllocateInfo.calloc(stack).`sType$Default`()
            allocateInfo.commandPool(this.commandPool)
            allocateInfo.level(0)
            allocateInfo.commandBufferCount(32)
            this.allocatedBuffers.limit(this.allocatedBuffers.limit() + 32)
            val buffers = this.allocatedBuffers.slice(0, 32)
            VulkanUtils.crashIfFailure(
                this.device, VK12.vkAllocateCommandBuffers(this.device.vkDevice(), allocateInfo, buffers), "Failed to allocate VkCommandBuffers"
            )
        } finally {
            stack.close()
        }
    }

    fun allocateBuffer(): VkCommandBuffer {
        if (!this.allocatedBuffers.hasRemaining()) {
            this.allocateMoreBuffers()
        }

        return VkCommandBuffer(this.allocatedBuffers.get(), this.device.vkDevice())
    }
}
