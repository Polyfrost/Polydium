package org.polyfrost.polydium.iris.mixin;

import com.mojang.blaze3d.vulkan.VulkanDevice;
import org.polyfrost.polydium.iris.vulkan.compat.VulkanEnabledFeatures;
import org.spongepowered.asm.mixin.Mixin;

// 26.2's VulkanDevice has no enabledFeatures field; MixinVulkanDevice stores and implements it.
@Mixin(VulkanDevice.class)
public interface VulkanDeviceAccessor extends VulkanEnabledFeatures {
}
