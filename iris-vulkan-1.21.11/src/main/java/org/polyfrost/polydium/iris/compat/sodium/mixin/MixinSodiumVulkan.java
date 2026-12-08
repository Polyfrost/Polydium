package org.polyfrost.polydium.iris.compat.sodium.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import org.polyfrost.polydium.vulkan.compat.RenderPassBackend;
import net.caffeinemc.mods.sodium.client.gui.SodiumOptions;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import org.polyfrost.polydium.iris.Iris;
import org.polyfrost.polydium.iris.pipeline.IrisPipelines;
import org.polyfrost.polydium.iris.pipeline.WorldRenderPass;
import org.polyfrost.polydium.iris.shadows.ShadowRenderingState;
import org.lwjgl.system.MemoryUtil;
import org.polyfrost.polydium.vulkan.sodium.SodiumVulkan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SodiumVulkan.class, remap = false)
public abstract class MixinSodiumVulkan {
	@Redirect(method = "render", at = @At(value = "FIELD", target = "Lnet/caffeinemc/mods/sodium/client/gui/SodiumOptions$PerformanceSettings;useBlockFaceCulling:Z"))
	private static boolean iris$disableBlockFaceCullingInShadowPass(SodiumOptions.PerformanceSettings instance) {
		if (ShadowRenderingState.areShadowsCurrentlyBeingRendered())
			return false;
		return instance.useBlockFaceCulling;
	}

	@Inject(method = "pipeline", at = @At("RETURN"))
	private static void iris$registerPipeline(TerrainRenderPass pass, CallbackInfoReturnable<RenderPipeline> cir) {
		if (Iris.isPackInUseQuick()) {
			IrisPipelines.registerPipeline(cir.getReturnValue());
		}
	}

	@Inject(method = "pushConstants", at = @At("HEAD"), cancellable = true)
	private static void iris$pushToWorldPass(RenderPassBackend pass, long address, int size, CallbackInfo ci) {
		if (pass instanceof WorldRenderPass world) {
			world.pushConstants(MemoryUtil.memByteBuffer(address, size));
			ci.cancel();
		}
	}
}
