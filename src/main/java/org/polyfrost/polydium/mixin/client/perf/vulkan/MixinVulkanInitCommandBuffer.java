package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 && < 26.3 {
/*import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanQueue;
import com.mojang.renderpearl.backend.vulkan.VulkanUtils;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.polyfrost.polydium.client.perf.VulkanInitCommandBuffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import org.polyfrost.lint.annotations.AllowInjector;

@Mixin(VulkanCommandEncoder.class)
public abstract class MixinVulkanInitCommandBuffer implements VulkanInitCommandBuffer {
    @Shadow
    @Final
    private VulkanDevice device;

    @Shadow
    private VulkanQueue.Submission submissionBuilder;

    @Shadow
    private @Nullable VkCommandBuffer currentCommandBuffer;

    @Shadow
    public abstract VkCommandBuffer allocateAndBeginTransientCommandBuffer();

    @Unique
    private @Nullable VkCommandBuffer polydium$initCommandBuffer;

    @Override
    public VkCommandBuffer polydium$objectInitCommandBuffer() {
        if (this.polydium$initCommandBuffer == null) {
            this.polydium$initCommandBuffer = this.allocateAndBeginTransientCommandBuffer();
        }
        return this.polydium$initCommandBuffer;
    }

    @AllowInjector.CancellableInject(reason = "Hands back the shared init command buffer, so vanilla must not begin another")
    @Inject(method = "textureInitCommandBuffer", at = @At("HEAD"), cancellable = true)
    private void polydium$textureInit(CallbackInfoReturnable<VkCommandBuffer> cir) {
        cir.setReturnValue(this.polydium$objectInitCommandBuffer());
    }

    @Inject(method = "endCommandBuffer", at = @At("HEAD"))
    private void polydium$submitInit(CallbackInfo ci) {
        VkCommandBuffer init = this.polydium$initCommandBuffer;
        if (init == null) {
            return;
        }
        this.polydium$initCommandBuffer = null;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VulkanCommandEncoder.memoryBarrier(init, stack);
        }
        VulkanUtils.crashIfFailure(this.device, VK12.vkEndCommandBuffer(init), "Failed to end VkCommandBuffer");

        if (this.currentCommandBuffer != null) {
            Object top = ((MixinVulkanInitCommandBufferSubmission) this.submissionBuilder).polydium$stages().top();
            List<VkCommandBuffer> buffers = ((MixinVulkanLazyTransientStageAccessor) top).polydium$commandBuffers();
            int index = buffers.indexOf(this.currentCommandBuffer);
            if (index >= 0) {
                buffers.add(index, init);
                return;
            }
        }
        this.submissionBuilder.executeCommands(init);
    }
}
*///?}
