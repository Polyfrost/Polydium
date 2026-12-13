package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.pipeline.PipelineCache;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if < 26.4
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;*/

import java.util.Set;

@Mixin(PipelineCache.class)
public abstract class MixinPipelineCacheFailures {
    @Unique
    private final Set<Object> polydium$failed = new ObjectOpenHashSet<>();

    //? if >= 26.4 {
    @Inject(method = "get(Lcom/mojang/blaze3d/pipeline/PipelineCache$Key;)Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline;", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/PipelineBuilder;compilePipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lcom/mojang/renderpearl/api/pipeline/RenderPassLayout$Subpass;Lcom/mojang/blaze3d/pipeline/ShaderSource;)Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline$Pending;"), cancellable = true)
    private void polydium$skipFailed(PipelineCache.Key key, CallbackInfoReturnable<CompiledRenderPipeline> cir) {
    //?} else {
    /*@Inject(method = "get", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/device/GpuDevice;compilePipeline(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lcom/mojang/renderpearl/api/pipeline/ShaderSource;Ljava/util/concurrent/Executor;)Ljava/util/concurrent/CompletableFuture;"), cancellable = true)
    private void polydium$skipFailed(RenderPipeline key, CallbackInfoReturnable<CompiledRenderPipeline> cir) {
    *///?}
        if (this.polydium$failed.contains(key)) {
            cir.setReturnValue(null);
        }
    }

    //? if >= 26.4 {
    @ModifyExpressionValue(method = "get(Lcom/mojang/blaze3d/pipeline/PipelineCache$Key;)Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline;", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline$Pending;finishCompile()Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline;"))
    private CompiledRenderPipeline polydium$recordFailed(CompiledRenderPipeline compiled, @Local(argsOnly = true) PipelineCache.Key key) {
    //?} else {
    /*@ModifyExpressionValue(method = "get", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline$Pending;finishCompile()Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline;"))
    private CompiledRenderPipeline polydium$recordFailed(CompiledRenderPipeline compiled, @Local(argsOnly = true) RenderPipeline key) {
    *///?}
        if (compiled == null) {
            this.polydium$failed.add(key);
        }
        return compiled;
    }

    @Inject(method = "clear", at = @At("HEAD"))
    private void polydium$forgetFailed(CallbackInfo ci) {
        this.polydium$failed.clear();
    }
}
//?}
