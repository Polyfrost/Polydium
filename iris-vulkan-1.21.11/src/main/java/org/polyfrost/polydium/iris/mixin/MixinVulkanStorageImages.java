package org.polyfrost.polydium.iris.mixin;

import org.polyfrost.polydium.vulkan.compat.GpuFormat;
import org.polyfrost.polydium.vulkan.VulkanConst;
import org.polyfrost.polydium.iris.targets.RenderTarget;
import org.lwjgl.vulkan.VK10;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VulkanConst.class)
public class MixinVulkanStorageImages {
	@Inject(method = "textureUsageToVk", at = @At("RETURN"), cancellable = true)
	private static void iris$storageUsage(int usage, GpuFormat format, CallbackInfoReturnable<Integer> cir) {
		if ((usage & RenderTarget.USAGE_STORAGE) != 0) {
			cir.setReturnValue(cir.getReturnValueI() | VK10.VK_IMAGE_USAGE_STORAGE_BIT);
		}
	}
}
