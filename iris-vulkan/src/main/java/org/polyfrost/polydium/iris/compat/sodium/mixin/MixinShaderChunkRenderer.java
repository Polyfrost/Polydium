package org.polyfrost.polydium.iris.compat.sodium.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.caffeinemc.mods.sodium.client.render.chunk.ShaderChunkRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkMeshFormats;
import org.polyfrost.polydium.iris.Iris;
import org.polyfrost.polydium.iris.pipeline.GraphicsBackend;
import org.polyfrost.polydium.iris.pipeline.IrisPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ShaderChunkRenderer.class)
public abstract class MixinShaderChunkRenderer {
	// No target arguments: compileProgram takes (TerrainRenderPass) before Sodium 0.9.3 and (TerrainRenderPass, ShaderCompilationParameters) after.
	@Inject(method = "compileProgram", at = @At("RETURN"))
	private void iris$preparePipelines(CallbackInfoReturnable<RenderPipeline> cir) {
		if (GraphicsBackend.isVulkan() && Iris.isPackInUseQuick()) {
			IrisPipelines.registerPipeline(cir.getReturnValue());
		}
	}

	@Redirect(method = "createShader", at = @At(value = "FIELD", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/ShaderChunkRenderer;vertexFormat:Lcom/mojang/blaze3d/vertex/VertexFormat;"))
	private VertexFormat iris$forceSoWeCanLookUpLater(ShaderChunkRenderer instance) {
		return ChunkMeshFormats.COMPACT.getVertexFormat();
	}
}
