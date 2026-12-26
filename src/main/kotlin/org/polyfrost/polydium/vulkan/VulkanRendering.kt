package org.polyfrost.polydium.vulkan

import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.KHRDynamicRendering
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkSubpassEndInfo

object VulkanRendering {
    @JvmStatic fun endRendering(device: VulkanDevice, commandBuffer: VkCommandBuffer) {
        if (device.dynamicRendering()) {
            KHRDynamicRendering.vkCmdEndRenderingKHR(commandBuffer)
        } else {
            val stack = MemoryStack.stackPush()
            try {
                VK12.vkCmdEndRenderPass2(commandBuffer, VkSubpassEndInfo.calloc(stack).`sType$Default`())
            } finally {
                stack.close()
            }
        }
    }
}
