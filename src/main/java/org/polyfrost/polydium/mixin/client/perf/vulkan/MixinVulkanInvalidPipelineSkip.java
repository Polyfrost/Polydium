package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 && < 26.3 {
/*import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPipeline;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.polyfrost.lint.annotations.AllowInjector;

// Matches vanilla GL: a pipeline whose shaders failed to compile (already logged by the device) skips its draws instead of crashing.
@Mixin(VulkanRenderPass.class)
public abstract class MixinVulkanInvalidPipelineSkip {
    @Shadow
    protected VulkanRenderPipeline pipeline;

    @AllowInjector.CancellableInject(reason = "Stops right before vanilla throws for an invalid pipeline, so the draw is skipped")
    @Inject(method = "setPipeline", at = @At(value = "NEW", target = "java/lang/IllegalStateException"), cancellable = true)
    private void polydium$skipInvalidPipeline(CallbackInfo ci) {
        ci.cancel();
    }

    @AllowInjector.CancellableInject(reason = "Stops right before vanilla throws for an invalid pipeline, so the draw is skipped")
    @Inject(
        method = {
            "drawIndexed(IIIII)V",
            "multiDrawIndexed(Ljava/nio/IntBuffer;III)V",
            "drawIndexedIndirect",
            "multiDraw(Ljava/nio/IntBuffer;III)V",
            "drawIndirect"
        },
        at = @At(value = "NEW", target = "java/lang/IllegalStateException"),
        cancellable = true
    )
    private void polydium$skipInvalidDraw(CallbackInfo ci) {
        if (this.pipeline != null) {
            ci.cancel();
        }
    }
}
*///?}
