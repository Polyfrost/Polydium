package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.vulkan.compat.GpuQueryPool
import java.nio.LongBuffer
import java.util.OptionalLong
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkQueryPoolCreateInfo

class VulkanQueryPool(private val device: VulkanDevice, private val size: Int) : GpuQueryPool, Destroyable {
    private val vkQueryPool: Long

    init {
        val stack = MemoryStack.stackPush()

        try {
            val createInfo = VkQueryPoolCreateInfo.calloc(stack).`sType$Default`()
            createInfo.queryType(2)
            createInfo.queryCount(size)
            val pointer = stack.callocLong(1)
            VulkanUtils.crashIfFailure(device, VK12.vkCreateQueryPool(device.vkDevice(), createInfo, null, pointer), "Cannot create query pool")
            this.vkQueryPool = pointer.get(0)
            VK12.vkResetQueryPool(device.vkDevice(), this.vkQueryPool, 0, size)
        } finally {
            stack.close()
        }
    }

    override fun size(): Int = this.size

    override fun getValue(index: Int): OptionalLong = this.getValues(index, 1)[0]

    override fun getValues(index: Int, count: Int): Array<OptionalLong> {
        if (index + count > this.size) {
            throw IndexOutOfBoundsException(
                "getValues would read out-of-bounds for an array of $count starting at $index, when total size is ${this.size}"
            )
        } else {
            val stack = MemoryStack.stackPush()

            try {
                val values = stack.callocLong(2 * count)
                VulkanUtils.crashIfFailure(
                    this.device, VK12.vkGetQueryPoolResults(this.device.vkDevice(), this.vkQueryPool, index, count, values, 16L, 5), "Cannot fetch query results"
                )

                return Array(count) { i -> if (values.get(i * 2 + 1) != 0L) OptionalLong.of(values.get(i * 2)) else OptionalLong.empty() }
            } finally {
                stack.close()
            }
        }
    }

    fun vkQueryPool(): Long = this.vkQueryPool

    override fun close() {
        this.device.createCommandEncoder().queueForDestroy(this)
    }

    override fun destroy() {
        VK12.vkDestroyQueryPool(this.device.vkDevice(), this.vkQueryPool, null)
    }
}
