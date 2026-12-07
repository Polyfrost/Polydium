package org.polyfrost.polydium.iris.mixin;

import org.polyfrost.polydium.vulkan.VulkanDevice;
import org.polyfrost.polydium.iris.vulkan.compat.VulkanEnabledFeatures;
import org.spongepowered.asm.mixin.Mixin;

// Polydium's VulkanDevice keeps no enabled feature set; MixinVulkanDevice stores and implements it.
@Mixin(VulkanDevice.class)
public interface VulkanDeviceAccessor extends VulkanEnabledFeatures {
}
