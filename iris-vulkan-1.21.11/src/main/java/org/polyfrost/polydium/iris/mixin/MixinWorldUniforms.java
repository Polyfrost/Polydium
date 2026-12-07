package org.polyfrost.polydium.iris.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import org.polyfrost.polydium.iris.Iris;
import org.polyfrost.polydium.iris.pipeline.IrisPipelines;
import org.polyfrost.polydium.iris.pipeline.IrisRenderingPipeline;
import org.polyfrost.polydium.iris.vertices.ImmediateState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.polyfrost.polydium.vulkan.VulkanRenderPass;

// World passes are WorldRenderPass instances, not VulkanRenderPass, so only passes outside the world reach this.
@Mixin(value = VulkanRenderPass.class, remap = false)
public abstract class MixinWorldUniforms {
	@Unique
	private boolean iris$skipDraw;

	// A pipeline the pack overrides, drawn outside the world pass, would read Iris-extended vertex data with the
	// vanilla vertex layout. Fixes an ETF crash bug.
	@Inject(method = "setPipeline", at = @At("HEAD"), cancellable = true)
	private void iris$checkPipeline(RenderPipeline pipeline, CallbackInfo ci) {
		this.iris$skipDraw = false;

		if (!(Iris.getPipelineManager().getPipelineNullable() instanceof IrisRenderingPipeline iris)
			|| !iris.shouldOverrideShaders() || ImmediateState.bypass || ImmediateState.temporarilyIgnorePass) {
			return;
		}

		var key = IrisPipelines.getPipeline(iris, pipeline);
		if (key != null && iris.getShaderMap().getShader(key) != null) {
			this.iris$skipDraw = true;
			ci.cancel();
		}
	}

	@Inject(method = {"draw", "drawIndexed", "drawIndirect", "drawIndexedIndirect",
		"multiDraw(Ljava/nio/IntBuffer;III)V", "multiDraw(Ljava/nio/IntBuffer;Ljava/nio/IntBuffer;I)V",
		"multiDrawIndexed(Ljava/nio/IntBuffer;III)V", "multiDrawIndexed(Lorg/lwjgl/PointerBuffer;Ljava/nio/IntBuffer;Ljava/nio/IntBuffer;I)V",
		"drawMultipleIndexed"}, at = @At("HEAD"), cancellable = true)
	private void iris$skipUnmappedDraw(CallbackInfo ci) {
		if (this.iris$skipDraw) {
			ci.cancel();
		}
	}
}
