package org.polyfrost.polydium.mesh.mixin.vk;

//? if >= 1.21.11 {
//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPipeline;
//?} else {
/*import org.polyfrost.polydium.vulkan.VulkanRenderPass;
import org.polyfrost.polydium.vulkan.VulkanRenderPipeline;
*///?}
import org.lwjgl.vulkan.VkCommandBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(VulkanRenderPass.class)
public interface VulkanRenderPassMeshAccessor {
    @Accessor("commandBuffer")
    VkCommandBuffer polydium$meshCommandBuffer();

    @Accessor("pipeline")
    VulkanRenderPipeline polydium$meshPipeline();

    @Accessor("hasDepth")
    boolean polydium$meshHasDepth();

    @Accessor("anyDescriptorDirty")
    void polydium$meshSetDescriptorDirty(boolean dirty);
}
//?}
