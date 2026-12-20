package org.polyfrost.polydium.mixin.client;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
//? if >= 26.4 {
import com.mojang.blaze3d.pipeline.PipelineBuilder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.ShaderSource;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
//?} else {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.ShaderSource;
import com.mojang.renderpearl.frontend.shaders.PipelineBuilder;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
*///?}
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import org.polyfrost.polydium.client.LegacyCoreShaders;
import org.spongepowered.asm.mixin.Mixin;

import java.util.function.Supplier;

@Mixin(PipelineBuilder.class)
public abstract class MixinLegacyCoreShaderCompile {
    //? if >= 26.4 {
    @WrapMethod(method = "compilePipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lcom/mojang/renderpearl/api/pipeline/RenderPassLayout$Subpass;Lcom/mojang/blaze3d/pipeline/ShaderSource;)Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline$Pending;")
    private CompiledRenderPipeline.Pending polydium$fallBackOnFailure(RenderPipeline pipeline, RenderPassLayout.Subpass subpass, ShaderSource source, Operation<CompiledRenderPipeline.Pending> original) {
        Supplier<CompiledRenderPipeline> result = LegacyCoreShaders.compile(pipeline.getLocation(), source, src -> {
            CompiledRenderPipeline.Pending pending = original.call(pipeline, subpass, src);
            return pending::finishCompile;
        });
        return result::get;
    }
    //?} else {
    /*@WrapMethod(method = "compilePipeline(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lcom/mojang/renderpearl/api/pipeline/ShaderSource;Ljava/util/concurrent/Executor;)Ljava/util/concurrent/CompletableFuture;")
    private CompletableFuture<CompiledRenderPipeline.Pending> polydium$fallBackOnFailure(RenderPipeline pipeline, ShaderSource source, Executor executor, Operation<CompletableFuture<CompiledRenderPipeline.Pending>> original) {
        Supplier<CompiledRenderPipeline> result = LegacyCoreShaders.compile(pipeline.getLocation(), source, src -> {
            CompletableFuture<CompiledRenderPipeline.Pending> pending = original.call(pipeline, src, executor);
            return () -> pending.join().finishCompile();
        });
        return CompletableFuture.completedFuture(result::get);
    }
    *///?}
}
//?}
