package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPipeline;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.polyfrost.polydium.client.perf.VulkanBlendColor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VulkanRenderPass.class)
public abstract class MixinVulkanBlendConstants {
    @Shadow
    @Final
    private VkCommandBuffer commandBuffer;

    @Shadow
    protected VulkanRenderPipeline pipeline;

    // At the tail because MixinVulkanBindSkip can drop the bind itself while the blend color has changed since
    @Inject(method = "setPipeline", at = @At("TAIL"))
    private void polydium$setBlendConstants(CallbackInfo ci) {
        VulkanBlendColor.pipelineBound(this.commandBuffer, ((VulkanBlendColor.Pipeline) (Object) this.pipeline).polydium$readsBlendConstants());
    }
}
//?}
