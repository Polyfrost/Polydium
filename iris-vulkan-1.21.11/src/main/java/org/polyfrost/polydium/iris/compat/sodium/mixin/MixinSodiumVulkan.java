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

/**
 * Sodium 0.8 for 1.21.11 has no Vulkan renderer; Polydium draws its terrain in {@link SodiumVulkan}. Its pipelines are
 * registered so world passes can map them to Iris terrain shaders. Its terrain pass comes from the backend encoder's
 * createRenderPass, which MixinWorldCommandEncoder already turns into a {@link WorldRenderPass}; its region push
 * constants are routed into that pass, which binds its own pipeline per draw.
 */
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
