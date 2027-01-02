package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import org.jspecify.annotations.Nullable;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.backend.api.RenderPassBackend;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.joml.Vector4fc;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkRect2D;
import org.lwjgl.vulkan.VkRenderingInfo;
import org.polyfrost.lint.annotations.AllowInjector;
import org.polyfrost.polydium.client.perf.IrisShaders;
import org.polyfrost.polydium.client.perf.VulkanDeferral;
import org.polyfrost.polydium.vulkan.VulkanCommandEncoder;
import org.polyfrost.polydium.vulkan.VulkanDevice;
import org.polyfrost.polydium.vulkan.VulkanGpuTextureView;
import org.polyfrost.polydium.vulkan.VulkanRenderPass;
import org.polyfrost.polydium.vulkan.checkpoints.CheckpointExtension;
import org.polyfrost.polydium.vulkan.compat.RenderPassDescriptor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.ByteBuffer;
import java.util.OptionalDouble;

@Mixin(VulkanCommandEncoder.class)
public abstract class MixinVulkanDeferralBackport implements VulkanDeferral.Host {
    //? if >= 26.1 {
    @Unique
    private static final String CREATE_RENDER_PASS = "createRenderPass(Lorg/polyfrost/polydium/vulkan/compat/RenderPassDescriptor;)Lcom/mojang/renderpearl/backend/api/RenderPassBackend;";
    //?} else {
    /*@Unique
    private static final String CREATE_RENDER_PASS = "createRenderPass(Lorg/polyfrost/polydium/vulkan/compat/RenderPassDescriptor;)Lorg/polyfrost/polydium/vulkan/compat/RenderPassBackend;";
    *///?}

    @Shadow
    private @Nullable VkCommandBuffer currentCommandBuffer;

    @Shadow
    private @Nullable VulkanRenderPass currentRenderPass;

    @Shadow
    @Final
    private VulkanDevice device;

    @Shadow
    @Final
    private CheckpointExtension.CheckpointStorage checkpointStorage;

    @SuppressWarnings("this-escape") // the object only keeps the reference; it doesn't call back during construction
    @Unique
    private final VulkanDeferral polydium$deferral = new VulkanDeferral(this);

    @Shadow
    public abstract void clearDepthTextureUnsynced(MemoryStack stack, GpuTexture depthTexture, double clearDepth);

    @Shadow
    private void clearColorTextureUnsynced(MemoryStack stack, GpuTexture colorTexture, Vector4fc clearColor) {
        throw new AssertionError();
    }

    @Shadow
    private void memoryBarrier(MemoryStack stack) {
        throw new AssertionError();
    }

    @Shadow
    public abstract VkCommandBuffer commandBuffer();

    @Override
    public VkCommandBuffer polydium$commandBuffer() {
        return this.commandBuffer();
    }

    @Override
    public void polydium$general(GpuTexture texture) {
        this.polydium$deferral.toGeneral(texture, false);
    }

    @Override
    public int polydium$transferSource(GpuTexture texture) {
        return this.polydium$deferral.toTransferSource(texture);
    }

    @Override
    public boolean polydium$readOnlySampling() {
        return true;
    }

    @Override
    public int polydium$sampledLayout(GpuTexture texture) {
        return this.polydium$deferral.sampledLayout(texture);
    }

    @WrapOperation(method = "submitRenderPass", at = @At(value = "INVOKE", target = "Lorg/polyfrost/polydium/vulkan/VulkanCommandEncoder;memoryBarrier(Lorg/lwjgl/system/MemoryStack;)V"))
    private void polydium$passEndBarrier(VulkanCommandEncoder encoder, MemoryStack stack, Operation<Void> original) {
        if (!VulkanDeferral.narrowPassEndBarrier(this.commandBuffer(), stack)) {
            original.call(encoder, stack);
        }
    }

    @Shadow
    private void beginLegacyRenderPass(MemoryStack stack, RenderPassDescriptor descriptor, VulkanGpuTextureView[] colorTextures, RenderPassDescriptor.@Nullable Attachment<OptionalDouble> depthAttachment, VkRect2D renderArea, int width, int height) {
        throw new AssertionError();
    }

    @Override
    public @Nullable VkCommandBuffer polydium$currentCommandBuffer() {
        return this.currentCommandBuffer;
    }

    @Override
    public @Nullable VulkanRenderPass polydium$currentRenderPass() {
        return this.currentRenderPass;
    }

    @Override
    public void polydium$setCurrentRenderPass(@Nullable VulkanRenderPass pass) {
        this.currentRenderPass = pass;
    }

    @Override
    public VulkanDevice polydium$device() {
        return this.device;
    }

    @Override
    public CheckpointExtension.CheckpointStorage polydium$checkpointStorage() {
        return this.checkpointStorage;
    }

    @Override
    public void polydium$clearColorUnsynced(MemoryStack stack, GpuTexture colorTexture, Vector4fc clearColor) {
        this.clearColorTextureUnsynced(stack, colorTexture, clearColor);
    }

    @Override
    public void polydium$clearDepthUnsynced(MemoryStack stack, GpuTexture depthTexture, double clearDepth) {
        this.clearDepthTextureUnsynced(stack, depthTexture, clearDepth);
    }

    @Override
    public void polydium$memoryBarrier(MemoryStack stack) {
        this.memoryBarrier(stack);
    }

    @Override
    public void polydium$sampled(GpuTextureView view) {
        this.polydium$deferral.sampled(view);
    }

    @Override
    public void polydium$endSuspendedPass() {
        this.polydium$deferral.endSuspendedPass();
    }

    @Override
    public void polydium$forgetOpenPass() {
        this.polydium$deferral.forgetOpenPass();
    }

    @Override
    public void polydium$submitRenderPass() {
        ((VulkanCommandEncoder) (Object) this).submitRenderPass();
    }

    @Override
    public boolean polydium$dynamicRendering() {
        return this.device.dynamicRendering();
    }

    @Override
    public void polydium$beginLegacyRenderPass(MemoryStack stack, RenderPassDescriptor descriptor, VkRect2D renderArea) {
        VulkanGpuTextureView[] colorTextures = new VulkanGpuTextureView[descriptor.colorAttachments().size()];
        for (int index = 0; index < colorTextures.length; index++) {
            RenderPassDescriptor.Attachment<?> color = descriptor.colorAttachments().get(index);
            colorTextures[index] = color != null ? (VulkanGpuTextureView) color.textureView() : null;
        }
        this.beginLegacyRenderPass(stack, descriptor, colorTextures, descriptor.depthAttachment(), renderArea, VulkanDeferral.outputWidth(descriptor), VulkanDeferral.outputHeight(descriptor));
    }

    @Inject(method = "commandBuffer", at = @At("HEAD"))
    private void polydium$flushBeforeCommand(CallbackInfoReturnable<VkCommandBuffer> cir) {
        this.polydium$deferral.flushBeforeCommand();
    }

    @Inject(method = "endCommandBuffer", at = @At("HEAD"))
    private void polydium$flushBeforeEnd(CallbackInfo ci) {
        this.polydium$deferral.flushBeforeEnd();
    }

    @WrapWithCondition(method = "clearDepthTexture", at = @At(value = "INVOKE", target = "Lorg/polyfrost/polydium/vulkan/VulkanCommandEncoder;clearDepthTextureUnsynced(Lorg/lwjgl/system/MemoryStack;Lcom/mojang/renderpearl/api/textures/GpuTexture;D)V"))
    private boolean polydium$deferDepthClear(VulkanCommandEncoder encoder, MemoryStack stack, GpuTexture depthTexture, double clearDepth) {
        this.polydium$deferral.deferDepthClear(depthTexture, clearDepth);
        return false;
    }

    @WrapWithCondition(method = {"clearColorTexture", "clearColorAndDepthTextures(Lcom/mojang/renderpearl/api/textures/GpuTexture;Lorg/joml/Vector4fc;Lcom/mojang/renderpearl/api/textures/GpuTexture;D)V"}, at = @At(value = "INVOKE", target = "Lorg/polyfrost/polydium/vulkan/VulkanCommandEncoder;clearColorTextureUnsynced(Lorg/lwjgl/system/MemoryStack;Lcom/mojang/renderpearl/api/textures/GpuTexture;Lorg/joml/Vector4fc;)V"))
    private boolean polydium$deferColorClear(VulkanCommandEncoder encoder, MemoryStack stack, GpuTexture colorTexture, Vector4fc clearColor) {
        this.polydium$deferral.deferColorClear(colorTexture, clearColor);
        return false;
    }

    @WrapWithCondition(method = "clearColorAndDepthTextures(Lcom/mojang/renderpearl/api/textures/GpuTexture;Lorg/joml/Vector4fc;Lcom/mojang/renderpearl/api/textures/GpuTexture;D)V", at = @At(value = "INVOKE", target = "Lorg/polyfrost/polydium/vulkan/VulkanCommandEncoder;clearDepthTextureUnsynced(Lorg/lwjgl/system/MemoryStack;Lcom/mojang/renderpearl/api/textures/GpuTexture;D)V"))
    private boolean polydium$deferPairedDepthClear(VulkanCommandEncoder encoder, MemoryStack stack, GpuTexture depthTexture, double clearDepth) {
        this.polydium$deferral.deferPairedDepthClear(depthTexture, clearDepth);
        return false;
    }

    @WrapWithCondition(method = {"clearColorTexture", "clearDepthTexture", "clearColorAndDepthTextures(Lcom/mojang/renderpearl/api/textures/GpuTexture;Lorg/joml/Vector4fc;Lcom/mojang/renderpearl/api/textures/GpuTexture;D)V"}, at = @At(value = "INVOKE", target = "Lorg/polyfrost/polydium/vulkan/VulkanCommandEncoder;memoryBarrier(Lorg/lwjgl/system/MemoryStack;)V"))
    private boolean polydium$deferClearBarrier(VulkanCommandEncoder encoder, MemoryStack stack) {
        return IrisShaders.packInUse();
    }

    @Inject(method = {"writeToTexture", "copyBufferToTexture", "copyTextureToBuffer"}, at = @At("HEAD"))
    private void polydium$flushClearOfTexture(CallbackInfo ci, @Local(argsOnly = true) GpuTexture texture) {
        this.polydium$deferral.touched(texture);
        this.polydium$deferral.toGeneral(texture, false);
    }

    @Inject(method = "copyTextureToTexture", at = @At("HEAD"))
    private void polydium$flushClearsOfCopy(CallbackInfo ci, @Local(argsOnly = true, ordinal = 0) GpuTexture source, @Local(argsOnly = true, ordinal = 1) GpuTexture destination) {
        this.polydium$deferral.touched(source);
        this.polydium$deferral.touched(destination);
        this.polydium$deferral.toGeneral(source, false);
        this.polydium$deferral.toGeneral(destination, false);
    }

    @Inject(method = {"clearColorTextureUnsynced", "clearDepthTextureUnsynced"}, at = @At("HEAD"))
    private void polydium$generalForClear(CallbackInfo ci, @Local(argsOnly = true) GpuTexture texture) {
        this.polydium$deferral.toGeneral(texture, texture.getDepthOrLayers() == 1);
    }

    @ModifyVariable(method = CREATE_RENDER_PASS, at = @At("HEAD"), argsOnly = true)
    private RenderPassDescriptor polydium$clearOnLoad(RenderPassDescriptor descriptor) {
        return this.polydium$deferral.clearOnLoad(descriptor);
    }

    @AllowInjector.OriginalCall(reason = "The open pass goes on, so hooks for starting one must not run")
    @WrapMethod(method = CREATE_RENDER_PASS)
    private RenderPassBackend polydium$continueSuspendedPass(RenderPassDescriptor descriptor, Operation<RenderPassBackend> original) {
        VulkanRenderPass pass = this.polydium$deferral.continueSuspendedPass(descriptor);
        return pass != null ? pass : original.call(descriptor);
    }

    @WrapOperation(method = CREATE_RENDER_PASS, at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/KHRDynamicRendering;vkCmdBeginRenderingKHR(Lorg/lwjgl/vulkan/VkCommandBuffer;Lorg/lwjgl/vulkan/VkRenderingInfo;)V"))
    private void polydium$attachmentLayouts(VkCommandBuffer commandBuffer, VkRenderingInfo renderingInfo, Operation<Void> original, RenderPassDescriptor descriptor) {
        if (this.polydium$dynamicRendering()) {
            this.polydium$deferral.beginRendering(commandBuffer, renderingInfo, descriptor);
        }
        original.call(commandBuffer, renderingInfo);
    }

    @Inject(method = CREATE_RENDER_PASS, at = @At("RETURN"))
    private void polydium$rememberDescriptor(RenderPassDescriptor descriptor, CallbackInfoReturnable<RenderPassBackend> cir) {
        this.polydium$deferral.rememberDescriptor(descriptor);
    }

    @Inject(method = "submit", at = @At("RETURN"))
    private void polydium$reportPassStats(CallbackInfo ci) {
        this.polydium$deferral.submitted();
    }

    @AllowInjector.OriginalCall(reason = "The pass stays open, so hooks for ending one must not run")
    @WrapMethod(method = "submitRenderPass")
    private void polydium$suspendPass(Operation<Void> original) {
        if (!this.polydium$deferral.suspendPass()) {
            original.call();
        }
    }

    @Inject(method = "writeToBuffer", at = @At("HEAD"))
    private void polydium$beginUpload(GpuBufferSlice destination, ByteBuffer data, CallbackInfo ci) {
        this.polydium$deferral.beginUpload(destination, data);
    }

    @Inject(method = "copyToBuffer", at = @At("HEAD"))
    private void polydium$beginCopy(GpuBufferSlice source, GpuBufferSlice target, CallbackInfo ci) {
        this.polydium$deferral.beginCopy(source, target);
    }

    @Inject(method = "writeTimestamp", at = @At("HEAD"))
    private void polydium$beginTimestamp(CallbackInfo ci) {
        this.polydium$deferral.beginTimestamp();
    }

    @Inject(method = {"writeTimestamp", "writeToBuffer", "copyToBuffer"}, at = @At("RETURN"))
    private void polydium$endDeferred(CallbackInfo ci) {
        this.polydium$deferral.endDeferred();
    }

    @WrapWithCondition(method = {"writeToBuffer", "copyToBuffer"}, at = @At(value = "INVOKE", target = "Lorg/polyfrost/polydium/vulkan/VulkanCommandEncoder;memoryBarrier(Lorg/lwjgl/system/MemoryStack;)V"))
    private boolean polydium$deferUploadBarrier(VulkanCommandEncoder encoder, MemoryStack stack) {
        this.polydium$deferral.deferUploadBarrier();
        return false;
    }
}
