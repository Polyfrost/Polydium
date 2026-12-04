//~ identifier
package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.5 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if < 26.3 {
/*import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
*///?}
//? if >= 1.21.11 && < 26.3
/*import com.mojang.renderpearl.api.pipeline.ShaderSource;*/
//? if < 1.21.11 {
/*import com.mojang.renderpearl.api.pipeline.ShaderType;
import net.minecraft.resources.Identifier;
*///?}
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.ShaderManager;
import org.polyfrost.polydium.client.perf.LazyPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if >= 26.3 {
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?} else {
/*import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}
//? if >= 26.4 {
/*import com.mojang.blaze3d.pipeline.PipelineBuilder;
import com.mojang.blaze3d.pipeline.PipelineCache;
import com.mojang.blaze3d.pipeline.ShaderSource;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
*///?}

import java.util.List;
//? if < 1.21.11
/*import java.util.function.BiFunction;*/

@Mixin(ShaderManager.class)
public abstract class MixinLazyPipelines {
    //? if >= 26.3 {
    @Inject(method = "reload", at = @At("HEAD"))
    private void polydium$rememberLazyPipelines(CallbackInfoReturnable<?> cir) {
    //?} else {
    /*@Inject(method = "apply(Lnet/minecraft/client/renderer/ShaderManager$Configs;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("HEAD"))
    private void polydium$rememberLazyPipelines(CallbackInfo ci) {
    *///?}
        LazyPipelines.remember();
    }

    //? if >= 26.4 {
    /*@WrapOperation(
        method = "lambda$reload$1",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ShaderManager;compilePipelines(Lcom/mojang/blaze3d/pipeline/PipelineBuilder;Lcom/mojang/blaze3d/pipeline/ShaderSource;Ljava/util/List;Ljava/util/concurrent/Executor;Ljava/util/concurrent/Executor;)Ljava/util/concurrent/CompletableFuture;")
    )
    private static CompletableFuture<List<CompiledRenderPipeline>> polydium$compileLazyPipelines(PipelineBuilder builder, ShaderSource source, List<PipelineCache.Key> required, Executor taskExecutor, Executor reloadExecutor, Operation<CompletableFuture<List<CompiledRenderPipeline>>> original) {
        CompletableFuture<List<CompiledRenderPipeline>> compiled = original.call(builder, source, required, taskExecutor, reloadExecutor);
        List<PipelineCache.Key> lazy = LazyPipelines.takeRemembered(required);
        if (lazy.isEmpty()) {
            return compiled;
        }
        List<CompletableFuture<CompiledRenderPipeline>> perKey = lazy.stream()
            .map(key -> original.call(builder, source, List.of(key), taskExecutor, reloadExecutor)
                .thenApply(List::getFirst)
                .exceptionally(e -> null))
            .toList();
        CompletableFuture<Void> stashed = Util.sequence(perKey).thenAccept(pipelines -> LazyPipelines.stash(lazy, pipelines));
        return compiled.thenCombine(stashed, (result, ignored) -> result);
    }

    @Inject(method = "apply", at = @At("TAIL"))
    private void polydium$insertLazyPipelines(CallbackInfo ci) {
        LazyPipelines.insertCompiled();
    }
    *///?} else if >= 26.3 {
    @WrapOperation(
        method = "lambda$reload$1",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderPipelines;optionalPipelines()Ljava/util/List;")
    )
    private static List<RenderPipeline> polydium$compileLazyPipelines(Operation<List<RenderPipeline>> original) {
        return LazyPipelines.withRemembered(LazyPipelines.needed(original.call()));
    }

    @WrapOperation(
        method = "lambda$reload$1",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderPipelines;requiredPipelines()Ljava/util/List;")
    )
    private static List<RenderPipeline> polydium$skipUnusedPipelines(Operation<List<RenderPipeline>> original) {
        return LazyPipelines.needed(original.call());
    }
    //?} else if >= 1.21.11 {
    /*@WrapOperation(
        method = "apply(Lnet/minecraft/client/renderer/ShaderManager$Configs;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/device/GpuDevice;precompilePipeline(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lcom/mojang/renderpearl/api/pipeline/ShaderSource;)Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline;")
    )
    private CompiledRenderPipeline polydium$compileLazyPipelines(GpuDevice device, RenderPipeline pipeline, ShaderSource source, Operation<CompiledRenderPipeline> original) {
        for (RenderPipeline lazy : LazyPipelines.withRemembered(List.of())) {
            device.precompilePipeline(lazy, source);
        }
        return original.call(device, pipeline, source);
    }
    *///?} else {
    /*@WrapOperation(
        method = "apply(Lnet/minecraft/client/renderer/ShaderManager$Configs;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/device/GpuDevice;precompilePipeline(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Ljava/util/function/BiFunction;)Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline;")
    )
    private CompiledRenderPipeline polydium$compileLazyPipelines(GpuDevice device, RenderPipeline pipeline, BiFunction<Identifier, ShaderType, String> source, Operation<CompiledRenderPipeline> original) {
        for (RenderPipeline lazy : LazyPipelines.withRemembered(List.of())) {
            device.precompilePipeline(lazy, source);
        }
        return original.call(device, pipeline, source);
    }
    *///?}
}
//?}
