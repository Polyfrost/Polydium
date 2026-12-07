package org.polyfrost.polydium.iris.mixin;

import org.polyfrost.polydium.vulkan.compat.GpuFormat;
import org.polyfrost.polydium.vulkan.VulkanConst;
import org.polyfrost.polydium.iris.backend.IrisGpuFormats;
import org.lwjgl.vulkan.VK10;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VulkanConst.class)
public class MixinVulkanConst {
	@Inject(method = "toVk(Lorg/polyfrost/polydium/vulkan/compat/GpuFormat;)I", at = @At("HEAD"), cancellable = true)
	private static void iris$packedFormat(GpuFormat format, CallbackInfoReturnable<Integer> cir) {
		if (format == IrisGpuFormats.RGB565_UNORM) {
			cir.setReturnValue(VK10.VK_FORMAT_R5G6B5_UNORM_PACK16);
		} else if (format == IrisGpuFormats.RGB5A1_UNORM) {
			cir.setReturnValue(VK10.VK_FORMAT_A1R5G5B5_UNORM_PACK16);
		} else if (format == IrisGpuFormats.RGBA4_UNORM) {
			cir.setReturnValue(VK10.VK_FORMAT_R4G4B4A4_UNORM_PACK16);
		} else if (format == IrisGpuFormats.RGB9E5_FLOAT) {
			cir.setReturnValue(VK10.VK_FORMAT_E5B9G9R9_UFLOAT_PACK32);
		}
	}
}
