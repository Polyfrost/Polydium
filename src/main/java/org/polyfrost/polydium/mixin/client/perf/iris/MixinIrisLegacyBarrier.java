package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkDependencyInfo;
import org.polyfrost.polydium.client.perf.VulkanSync;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.vulkan.VulkanSynchronization", remap = false)
public class MixinIrisLegacyBarrier {
    @Unique
    @WrapOperation(
            method = "sync",
            at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/KHRSynchronization2;vkCmdPipelineBarrier2KHR(Lorg/lwjgl/vulkan/VkCommandBuffer;Lorg/lwjgl/vulkan/VkDependencyInfo;)V")
    )
    private void polydium$inline$legacyBarrier(VkCommandBuffer commandBuffer, VkDependencyInfo info, Operation<Void> original) {
        if (VulkanSync.sync2) {
            original.call(commandBuffer, info);
        } else {
            VulkanSync.pipelineBarrier(commandBuffer, info);
        }
    }
}
//?}
