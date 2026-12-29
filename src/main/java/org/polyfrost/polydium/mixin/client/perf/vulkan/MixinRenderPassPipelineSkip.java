package org.polyfrost.polydium.mixin.client.perf.vulkan;

import org.jspecify.annotations.Nullable;

//? if >= 26.2 && < 26.3 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.backend.api.RenderPassBackend;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
import org.polyfrost.polydium.client.perf.IrisShaders;
import org.spongepowered.asm.mixin.Final;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(RenderPass.class)
public abstract class MixinRenderPassPipelineSkip {
    @Shadow
    @Final
    private RenderPassBackend backend;

    @Unique
    private @Nullable RenderPipeline polydium$requestedPipeline;

    @Unique
    private byte polydium$backendKind;

    @Unique
    private boolean polydium$tracksBackend() {
        byte kind = this.polydium$backendKind;
        if (kind == 0) {
            boolean tracked = this.backend instanceof VulkanRenderPass
                || ("com.mojang.renderpearl.backend.opengl.GlRenderPass".equals(this.backend.getClass().getName()) && !IrisShaders.packInUse());
            kind = this.polydium$backendKind = (byte) (tracked ? 1 : 2);
        }
        return kind == 1;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @AllowInjector.OriginalCall(reason = "Remembers the pipeline only once the original has bound it")
    @WrapMethod(method = "setPipeline")
    private void polydium$skipRebind(RenderPipeline pipeline, Operation<Void> original) {
        if (pipeline != null && pipeline == this.polydium$requestedPipeline) {
            return;
        }
        this.polydium$requestedPipeline = null;
        original.call(pipeline);
        if (this.polydium$tracksBackend()) {
            this.polydium$requestedPipeline = pipeline;
        }
    }
}
*///?}
