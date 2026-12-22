package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.QuadParticleFeatureRenderer;
import org.polyfrost.polydium.client.perf.ParticleInstances;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Mixin(QuadParticleFeatureRenderer.class)
public abstract class MixinParticleInstance {
    @WrapOperation(
        method = "prepareGroup",
        at = @At(value = "INVOKE", target = "Ljava/util/Map;computeIfAbsent(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;")
    )
    private Object polydium$appendInstancedDraw(Map<Object, Object> draws, Object layer, Function<Object, Object> append, Operation<Object> original,
                                                @Local(argsOnly = true) FeatureFrameContext context,
                                                @Local(argsOnly = true) List<QuadParticleFeatureRenderer.Submit> submits) {
        if (!draws.containsKey(layer) && ParticleInstances.usable((SingleQuadParticle.Layer) layer, submits)) {
            draws.put(layer, context.stagedVertexBuffer().appendDraw(ParticleInstances.FORMAT, PrimitiveTopology.QUADS, null));
        }
        return original.call(draws, layer, append);
    }

    @WrapOperation(
        method = "drawLayers",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/StagedVertexBuffer;getExecuteInfo(Lnet/minecraft/client/renderer/StagedVertexBuffer$Draw;)Lnet/minecraft/client/renderer/StagedVertexBuffer$ExecuteInfo;")
    )
    private static StagedVertexBuffer.ExecuteInfo polydium$checkFormat(StagedVertexBuffer buffer, StagedVertexBuffer.Draw draw,
                                                                       Operation<StagedVertexBuffer.ExecuteInfo> original,
                                                                       @Share("instanced") LocalBooleanRef instanced) {
        instanced.set(((MixinParticleInstanceDraw) draw).polydium$format() == ParticleInstances.FORMAT);
        return original.call(buffer, draw);
    }

    //? if >= 26.4 {
    @ModifyArg(method = "drawLayers", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getCompiledPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lcom/mojang/renderpearl/api/pipeline/RenderPassLayout$Subpass;)Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline;"), index = 0)
    //?} else if >= 26.3 {
    /*@ModifyArg(method = "drawLayers", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getCompiledPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;)Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline;"), index = 0)
    *///?} else {
    /*@ModifyArg(method = "drawLayers", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;setPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;)V"), index = 0)
    *///?}
    private static RenderPipeline polydium$instancedPipeline(RenderPipeline pipeline, @Share("instanced") LocalBooleanRef instanced) {
        return instanced.get() ? ParticleInstances.pipeline(pipeline) : pipeline;
    }

    // A buffer offset instead of firstInstance, which not every device supports
    @ModifyArg(
        method = "drawLayers",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;setVertexBuffer(ILcom/mojang/renderpearl/api/buffers/GpuBufferSlice;)V"),
        index = 1
    )
    private static GpuBufferSlice polydium$sliceInstances(GpuBufferSlice vertices, @Local StagedVertexBuffer.ExecuteInfo info,
                                                          @Share("instanced") LocalBooleanRef instanced) {
        return instanced.get()
            ? info.vertexBuffer().slice((long) info.baseVertex() * ParticleInstances.STRIDE, (long) (info.indexCount() / 6) * ParticleInstances.STRIDE)
            : vertices;
    }

    @WrapOperation(
        method = "drawLayers",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;drawIndexed(IIIII)V")
    )
    private static void polydium$drawInstances(RenderPass pass, int indexCount, int instanceCount, int firstIndex, int baseVertex, int firstInstance,
                                               Operation<Void> original, @Share("instanced") LocalBooleanRef instanced) {
        if (instanced.get()) {
            original.call(pass, 6, indexCount / 6, 0, 0, 0);
        } else {
            original.call(pass, indexCount, instanceCount, firstIndex, baseVertex, firstInstance);
        }
    }
}
//?}
