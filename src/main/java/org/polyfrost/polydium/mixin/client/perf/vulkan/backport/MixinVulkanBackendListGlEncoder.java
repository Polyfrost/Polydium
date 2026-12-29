package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import org.spongepowered.asm.mixin.Mixin;

/**
 * Lets the mixin plugin make the first class the superclass of the second, for mods that cast to it.
 */
@Mixin(targets = {"com.mojang.blaze3d.opengl.GlCommandEncoder", "org.polyfrost.polydium.vulkan.VulkanCommandEncoder"})
public class MixinVulkanBackendListGlEncoder {
}
