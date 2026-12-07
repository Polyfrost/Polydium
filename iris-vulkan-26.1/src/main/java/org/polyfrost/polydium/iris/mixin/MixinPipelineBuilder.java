package org.polyfrost.polydium.iris.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.ShaderSource;
import org.polyfrost.polydium.vulkan.VulkanDevice;
import org.polyfrost.polydium.vulkan.VulkanRenderPipeline;
import org.polyfrost.polydium.iris.pipeline.IrisPipelines;
import org.polyfrost.polydium.iris.vertices.ImmediateState;
import org.spongepowered.asm.mixin.Mixin;

// Vanilla pipelines compile lazily mid-frame, so they must see their declared vertex formats, not Iris's extended ones.
@Mixin(VulkanDevice.class)
public class MixinPipelineBuilder {
	@WrapMethod(method = "compilePipeline")
	private VulkanRenderPipeline iris$useDeclaredVertexFormats(RenderPipeline pipeline, ShaderSource shaderSource,
		Operation<VulkanRenderPipeline> original) {
		IrisPipelines.registerPipeline(pipeline);
		boolean previous = ImmediateState.skipExtension.get();
		ImmediateState.skipExtension.set(true);
		try {
			return original.call(pipeline, shaderSource);
		} finally {
			ImmediateState.skipExtension.set(previous);
		}
	}
}
