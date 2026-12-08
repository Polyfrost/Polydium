package org.polyfrost.polydium.iris.mixin;

import com.mojang.blaze3d.vulkan.VulkanDevice;
import org.polyfrost.polydium.iris.vulkan.compat.VulkanEnabledFeatures;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(VulkanDevice.class)
public interface VulkanDeviceAccessor extends VulkanEnabledFeatures {
}
