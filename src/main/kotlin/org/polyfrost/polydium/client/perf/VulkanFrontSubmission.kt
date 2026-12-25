package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.VulkanQueue
//?} else
/*import org.polyfrost.polydium.vulkan.VulkanQueue*/
import org.lwjgl.vulkan.VkCommandBuffer

interface VulkanFrontSubmission {
    fun `polydium$executeFirst`(commandBuffer: VkCommandBuffer?, queue: VulkanQueue) {
        throw UnsupportedOperationException()
    }

    fun `polydium$firstStage`(): Any {
        throw UnsupportedOperationException()
    }
}
//?}
