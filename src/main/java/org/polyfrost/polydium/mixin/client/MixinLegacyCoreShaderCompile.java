package org.polyfrost.polydium.mixin.client;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
//? if >= 26.4 {
import com.mojang.blaze3d.pipeline.PipelineBuilder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.ShaderSource;
import com.mojang.datafixers.util.Pair;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
//?} else {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.ShaderSource;
import com.mojang.renderpearl.backend.api.BackendRenderPipeline;
import com.mojang.renderpearl.frontend.shaders.PipelineBuilder;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
*///?}
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.client.LegacyCoreShaders;
import org.spongepowered.asm.mixin.Mixin;

import java.util.function.Supplier;

@Mixin(PipelineBuilder.class)
public abstract class MixinLegacyCoreShaderCompile {
    //? if >= 26.4 {
    @WrapMethod(method = "compilePipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lcom/mojang/renderpearl/api/pipeline/RenderPassLayout$Subpass;Lcom/mojang/blaze3d/pipeline/ShaderSource;)Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline$Pending;")
    private CompiledRenderPipeline.Pending polydium$fallBackOnFailure(RenderPipeline pipeline, RenderPassLayout.Subpass subpass, ShaderSource source, Operation<CompiledRenderPipeline.Pending> original) {
        if (!LegacyCoreShaders.hasFallback(source)) return original.call(pipeline, subpass, source);
        Supplier<CompiledRenderPipeline> first;
        try {
            first = original.call(pipeline, subpass, source)::finishCompile;
        } catch (RuntimeException e) {
            first = () -> {
                throw e;
            };
        }
        Supplier<CompiledRenderPipeline> result = LegacyCoreShaders.retry(pipeline.getLocation(), Pair.of(pipeline, subpass), source, first,
                src -> original.call(pipeline, subpass, src).finishCompile());
        return result::get;
    }

    @WrapMethod(method = "generateBackendCreateInfo")
    private CompiledRenderPipeline.@Nullable CreateInfo polydium$fallBackOnCompileError(RenderPipeline pipeline, RenderPassLayout.Subpass subpass, ShaderSource source, Operation<CompiledRenderPipeline.CreateInfo> original) {
        return LegacyCoreShaders.retryFrontend(pipeline.getLocation(), Pair.of(pipeline, subpass), source, original.call(pipeline, subpass, source),
                src -> original.call(pipeline, subpass, src));
    }
    //?} else {
    /*@WrapMethod(method = "compilePipeline(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lcom/mojang/renderpearl/api/pipeline/ShaderSource;Ljava/util/concurrent/Executor;)Ljava/util/concurrent/CompletableFuture;")
    private CompletableFuture<CompiledRenderPipeline.Pending> polydium$fallBackOnFailure(RenderPipeline pipeline, ShaderSource source, Executor executor, Operation<CompletableFuture<CompiledRenderPipeline.Pending>> original) {
        CompletableFuture<CompiledRenderPipeline.Pending> first = original.call(pipeline, source, executor);
        if (!LegacyCoreShaders.hasFallback(source)) return first;
        return first.handle((pending, error) -> {
            Supplier<CompiledRenderPipeline> result = LegacyCoreShaders.retry(pipeline.getLocation(), pipeline, source, () -> {
                if (error != null) throw error instanceof RuntimeException e ? e : new CompletionException(error);
                return pending.finishCompile();
            }, src -> original.call(pipeline, src, (Executor) Runnable::run).join().finishCompile());
            return result::get;
        });
    }

    @WrapMethod(method = "generateBackendCreateInfo")
    private BackendRenderPipeline.@Nullable CreateInfo polydium$fallBackOnCompileError(RenderPipeline pipeline, ShaderSource source, ReferenceArrayList<BackendRenderPipeline.CreateInfo.Shader> shaders, Object2IntOpenHashMap<String> bindings, Operation<BackendRenderPipeline.CreateInfo> original) {
        return LegacyCoreShaders.retryFrontend(pipeline.getLocation(), pipeline, source, original.call(pipeline, source, shaders, bindings), src -> {
            shaders.clear();
            bindings.clear();
            return original.call(pipeline, src, shaders, bindings);
        });
    }
    *///?}
}
//?}
