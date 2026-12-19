package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.VulkanQueue;
//?} else
/*import org.polyfrost.polydium.vulkan.VulkanQueue;*/
import org.lwjgl.vulkan.VkCommandBuffer;

public interface VulkanFrontSubmission {
    default void polydium$executeFirst(VkCommandBuffer commandBuffer, VulkanQueue queue) {
        throw new UnsupportedOperationException();
    }

    default Object polydium$firstStage() {
        throw new UnsupportedOperationException();
    }
}
//?}
