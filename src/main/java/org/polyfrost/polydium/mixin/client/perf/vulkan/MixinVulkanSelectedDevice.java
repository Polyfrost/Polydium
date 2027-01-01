package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.renderpearl.backend.vulkan.VulkanBackend;
import com.mojang.renderpearl.backend.vulkan.VulkanPhysicalDevice;
import org.polyfrost.polydium.client.VulkanAvailability;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VulkanBackend.class)
public abstract class MixinVulkanSelectedDevice {
    @ModifyReturnValue(method = "findPhysicalDevice", at = @At("RETURN"))
    private static VulkanPhysicalDevice polydium$recordDevice(VulkanPhysicalDevice device) {
        VulkanAvailability.recordDevice(device.vkPhysicalDeviceProperties().deviceType());
        return device;
    }
}
//?}
