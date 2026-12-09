package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
//? if >= 26.4 {
/*import com.mojang.blaze3d.pipeline.PipelineBuilder;
import com.mojang.blaze3d.pipeline.ShaderSource;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import org.polyfrost.polydium.mixin.client.perf.FrontendGpuDeviceAccessor;
*///?} else {
import com.mojang.renderpearl.api.pipeline.ShaderSource;
import com.mojang.renderpearl.backend.api.BackendRenderPipeline;
import com.mojang.renderpearl.backend.api.GpuDeviceBackend;
import com.mojang.renderpearl.frontend.shaders.PipelineBuilder;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}
import org.polyfrost.polydium.client.perf.VulkanPipelineCache;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(PipelineBuilder.class)
public abstract class MixinPipelineBuilderCompileGuard {
    //? if >= 26.4 {
    /*@Shadow
    @Final
    private GpuDevice device;

    // the device closes first and drains compiles, so the GLSL compiler isn't freed under a running compile
    @WrapMethod(method = "generateBackendCreateInfo")
    private CompiledRenderPipeline.CreateInfo polydium$compileWhileOpen(RenderPipeline pipeline, RenderPassLayout.Subpass subpass, ShaderSource source, Operation<CompiledRenderPipeline.CreateInfo> original) {
        if (((FrontendGpuDeviceAccessor) this.device).polydium$backend() instanceof VulkanPipelineCache.Holder holder) {
            return holder.polydium$pipelineCache().compile(() -> original.call(pipeline, subpass, source));
        }
        return original.call(pipeline, subpass, source);
    }
    *///?} else {
    @Shadow
    @Final
    private GpuDeviceBackend backendDevice;

    @WrapMethod(method = "generateBackendCreateInfo")
    private BackendRenderPipeline.CreateInfo polydium$compileWhileOpen(RenderPipeline pipeline, ShaderSource source, ReferenceArrayList<BackendRenderPipeline.CreateInfo.Shader> shaders, Object2IntOpenHashMap<String> bindings, Operation<BackendRenderPipeline.CreateInfo> original) {
        if (this.backendDevice instanceof VulkanPipelineCache.Holder holder) {
            return holder.polydium$pipelineCache().compile(() -> original.call(pipeline, source, shaders, bindings));
        }
        return original.call(pipeline, source, shaders, bindings);
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void polydium$stopCompiles(CallbackInfo ci) {
        if (this.backendDevice instanceof VulkanPipelineCache.Holder holder) {
            holder.polydium$pipelineCache().closeDevice();
        }
    }
    //?}
}
//?}
