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

    //? if >= 26.3 {
    @WrapOperation(
        method = "lambda$reload$1",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderPipelines;optionalPipelines()Ljava/util/List;")
    )
    private static List<RenderPipeline> polydium$compileLazyPipelines(Operation<List<RenderPipeline>> original) {
        return LazyPipelines.withRemembered(original.call());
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
//?} else if >= 1.21.4 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.client.renderer.ShaderProgram;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShaderManager.class)
public abstract class MixinLazyPipelines {
    @Unique
    private List<ShaderProgram> polydium$lazyPrograms = List.of();

    @Inject(method = "apply(Lnet/minecraft/client/renderer/ShaderManager$Configs;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("HEAD"))
    private void polydium$forgetLazyPrograms(CallbackInfo ci) {
        this.polydium$lazyPrograms = List.of();
    }

    @WrapOperation(
        method = "apply(Lnet/minecraft/client/renderer/ShaderManager$Configs;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ShaderManager$CompilationCache;close()V")
    )
    private void polydium$rememberLazyPrograms(@Coerce Object cache, Operation<Void> original) {
        List<ShaderProgram> programs = new ArrayList<>();
        ((ShaderCompilationCacheAccessor) cache).polydium$programs().forEach((program, compiled) -> {
            if (compiled.isPresent()) {
                programs.add(program);
            }
        });
        this.polydium$lazyPrograms = programs;
        original.call(cache);
    }

    @WrapOperation(
        method = "apply(Lnet/minecraft/client/renderer/ShaderManager$Configs;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/ShaderManager;compilationCache:Lnet/minecraft/client/renderer/ShaderManager$CompilationCache;", opcode = Opcodes.PUTFIELD)
    )
    private void polydium$compileLazyPrograms(ShaderManager manager, @Coerce Object cache, Operation<Void> original) {
        original.call(manager, cache);
        List<ShaderProgram> programs = this.polydium$lazyPrograms;
        this.polydium$lazyPrograms = List.of();
        ShaderCompilationCacheAccessor compilation = (ShaderCompilationCacheAccessor) cache;
        for (ShaderProgram program : programs) {
            if (!compilation.polydium$programs().containsKey(program)) {
                try {
                    compilation.polydium$getOrCompileProgram(program);
                } catch (Exception e) {
                }
            }
        }
    }
}
*///?}
