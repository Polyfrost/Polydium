package org.polyfrost.polydium.mesh.mixin.vk;

//? if >= 1.21.11 {
//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
//?} else {
/*import org.polyfrost.polydium.vulkan.VulkanCommandEncoder;
import org.polyfrost.polydium.vulkan.VulkanDevice;
import org.polyfrost.polydium.vulkan.VulkanRenderPass;
*///?}
import org.lwjgl.vulkan.VkCommandBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(VulkanCommandEncoder.class)
public interface VulkanEncoderMeshAccessor {
    @Invoker("commandBuffer")
    VkCommandBuffer polydium$meshCommandBuffer();

    @Accessor("device")
    VulkanDevice polydium$meshDevice();

    @Accessor("currentRenderPass")
    VulkanRenderPass polydium$meshCurrentRenderPass();
}
//?}
