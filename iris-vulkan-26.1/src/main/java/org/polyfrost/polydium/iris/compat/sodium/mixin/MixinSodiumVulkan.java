package org.polyfrost.polydium.iris.compat.sodium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderPassBackend;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.caffeinemc.mods.sodium.client.gui.SodiumOptions;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import org.polyfrost.polydium.iris.Iris;
import org.polyfrost.polydium.iris.pipeline.IrisPipelines;
import org.polyfrost.polydium.iris.pipeline.WorldRenderPass;
import org.polyfrost.polydium.iris.shadows.ShadowRenderingState;
import org.lwjgl.system.MemoryUtil;
import org.polyfrost.polydium.vulkan.VulkanCommandEncoder;
import org.polyfrost.polydium.vulkan.sodium.SodiumVulkan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Supplier;

/**
 * Sodium 0.9.2 for 26.1 has no Vulkan renderer; Polydium draws its terrain in {@link SodiumVulkan}. Its pipelines are
 * registered so world passes can map them to Iris terrain shaders. Its terrain pass is opened on the backend encoder,
 * past vanilla's CommandEncoder, so it is wrapped here, and its region push constants are routed into
 * {@link WorldRenderPass}, which binds its own pipeline per draw.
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

	@WrapOperation(method = "draw", at = @At(value = "INVOKE", target = "Lorg/polyfrost/polydium/vulkan/VulkanCommandEncoder;createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalInt;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/blaze3d/systems/RenderPassBackend;"))
	private static RenderPassBackend iris$worldPass(VulkanCommandEncoder encoder, Supplier<String> label, GpuTextureView colorTexture,
		OptionalInt clearColor, GpuTextureView depthTexture, OptionalDouble clearDepth, Operation<RenderPassBackend> original) {
		var pass = WorldRenderPass.open(label, colorTexture, depthTexture);
		return pass != null ? pass : original.call(encoder, label, colorTexture, clearColor, depthTexture, clearDepth);
	}
}
