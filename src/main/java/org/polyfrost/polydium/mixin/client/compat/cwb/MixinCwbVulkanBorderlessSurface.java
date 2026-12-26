package org.polyfrost.polydium.mixin.client.compat.cwb;

//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.VulkanGpuSurface;
import org.lwjgl.vulkan.VkSwapchainCreateInfoKHR;
import org.polyfrost.polydium.compat.CwbBorderlessPresent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(VulkanGpuSurface.class)
public abstract class MixinCwbVulkanBorderlessSurface {
    @ModifyArg(
            method = "configure",
            at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/KHRSwapchain;vkCreateSwapchainKHR(Lorg/lwjgl/vulkan/VkDevice;Lorg/lwjgl/vulkan/VkSwapchainCreateInfoKHR;Lorg/lwjgl/vulkan/VkAllocationCallbacks;Ljava/nio/LongBuffer;)I"),
            index = 1
    )
    private VkSwapchainCreateInfoKHR polydium$disallowFullScreenExclusive(VkSwapchainCreateInfoKHR info) {
        CwbBorderlessPresent.chainSwapchain(info);
        return info;
    }
}
//?}
