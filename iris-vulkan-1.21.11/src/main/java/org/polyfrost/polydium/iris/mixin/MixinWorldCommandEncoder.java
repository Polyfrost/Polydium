package org.polyfrost.polydium.iris.mixin;

import com.mojang.blaze3d.textures.GpuTextureView;
import org.polyfrost.polydium.iris.pipeline.WorldRenderPass;
import org.polyfrost.polydium.vulkan.VulkanCommandEncoder;
import org.polyfrost.polydium.vulkan.compat.RenderPassBackend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Supplier;

// 1.21.11 has no CommandEncoder frontend: vanilla, mods and Polydium's Sodium terrain all reach this overload directly.
@Mixin(VulkanCommandEncoder.class)
public abstract class MixinWorldCommandEncoder {
	@Inject(method = "createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalInt;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lorg/polyfrost/polydium/vulkan/compat/RenderPassBackend;", at = @At("HEAD"), cancellable = true)
	private void iris$worldPass(Supplier<String> label, GpuTextureView colorTexture, OptionalInt clearColor, GpuTextureView depthTexture,
		OptionalDouble clearDepth, CallbackInfoReturnable<RenderPassBackend> cir) {
		var pass = WorldRenderPass.open(label, colorTexture, depthTexture);
		if (pass != null) {
			cir.setReturnValue(pass);
		}
	}
}
