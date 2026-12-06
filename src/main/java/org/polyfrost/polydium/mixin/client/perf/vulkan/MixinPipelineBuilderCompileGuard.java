package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.ShaderSource;
import com.mojang.renderpearl.backend.api.BackendRenderPipeline;
import com.mojang.renderpearl.backend.api.GpuDeviceBackend;
import com.mojang.renderpearl.frontend.shaders.PipelineBuilder;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
import org.polyfrost.polydium.client.perf.VulkanPipelineCache;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PipelineBuilder.class)
public abstract class MixinPipelineBuilderCompileGuard {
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
}
//?}
