package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.renderpearl.backend.api.RenderPassBackend;
//? if >= 26.3 {
import com.mojang.renderpearl.backend.api.BackendRenderPipeline;
import com.mojang.renderpearl.frontend.FrontendRenderPass;
//?} else {
/*import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
*///?}
import org.polyfrost.polydium.client.perf.VulkanPassPool;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

//? if >= 26.3 {
@Mixin(FrontendRenderPass.class)
//?} else
/*@Mixin(RenderPass.class)*/
public abstract class MixinRenderPassPoolRelease {
    @Shadow
    @Final
    private RenderPassBackend backend;

    @Shadow
    private boolean isClosed;

    @WrapWithCondition(method = "close", at = @At(value = "INVOKE", target = "Ljava/lang/Runnable;run()V"))
    private boolean polydium$releaseBackend(Runnable onFinish) {
        if (this.backend instanceof VulkanPassPool.Releasable releasable) {
            releasable.polydium$release();
        }
        VulkanPassPool.sweep();
        return true;
    }

    //? if >= 26.3 {
    @WrapWithCondition(
            method = "setPipeline",
            at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/api/RenderPassBackend;setPipeline(Lcom/mojang/renderpearl/backend/api/BackendRenderPipeline;)V")
    )
    private boolean polydium$skipClosedPipeline(RenderPassBackend backend, BackendRenderPipeline pipeline) {
        return !this.isClosed;
    }

    @WrapWithCondition(
            method = "setUniform(Ljava/lang/String;Ljava/lang/Object;)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/api/RenderPassBackend;setUniform(ILjava/lang/Object;)V")
    )
    private boolean polydium$skipClosedUniform(RenderPassBackend backend, int index, Object value) {
        return !this.isClosed;
    }
    //?} else {
    /*@WrapWithCondition(
        method = "bindTexture",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/api/RenderPassBackend;bindTexture(Ljava/lang/String;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lcom/mojang/renderpearl/api/textures/GpuSampler;)V")
    )
    private boolean polydium$skipClosedTexture(RenderPassBackend backend, String name, GpuTextureView textureView, GpuSampler sampler) {
        return !this.isClosed;
    }

    @WrapWithCondition(
        method = "setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/buffers/GpuBuffer;)V",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/api/RenderPassBackend;setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/buffers/GpuBuffer;)V")
    )
    private boolean polydium$skipClosedBuffer(RenderPassBackend backend, String name, GpuBuffer value) {
        return !this.isClosed;
    }

    @WrapWithCondition(
        method = "setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;)V",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/api/RenderPassBackend;setUniform(Ljava/lang/String;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;)V")
    )
    private boolean polydium$skipClosedSlice(RenderPassBackend backend, String name, GpuBufferSlice value) {
        return !this.isClosed;
    }
    *///?}
}
//?}
