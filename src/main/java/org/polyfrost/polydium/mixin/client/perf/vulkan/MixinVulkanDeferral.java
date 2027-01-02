package org.polyfrost.polydium.mixin.client.perf.vulkan;

import org.jspecify.annotations.Nullable;

import org.polyfrost.lint.annotations.AllowInjector;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.backend.api.RenderPassBackend;
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
import com.mojang.renderpearl.backend.vulkan.checkpoints.CheckpointExtension;
import org.joml.Vector4fc;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VkCommandBuffer;
//? if < 26.4 {
/*import org.lwjgl.vulkan.VkRect2D;
import org.lwjgl.vulkan.VkRenderingInfo;
import org.polyfrost.polydium.client.perf.VulkanLegacyRendering;
import org.polyfrost.polydium.client.perf.VulkanLegacyDevice;
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;
*///?}
import org.polyfrost.polydium.client.perf.IrisShaders;
import org.polyfrost.polydium.client.perf.VulkanDeferral;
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

@AllowInjector.DuckInterface(reason = "Mixin can stand down at runtime; callers check instanceof, which injection makes always true")
@Mixin(VulkanCommandEncoder.class)
public abstract class MixinVulkanDeferral implements VulkanDeferral.Host {
    //? if < 26.4 {
    /*@Unique
    private static final String polydium$DESCRIPTOR_WRITE = "org.polyfrost.polydium.mixin.client.perf.vulkan.MixinVulkanDescriptorWrite";
    @Unique
    private static final boolean polydium$READ_ONLY_SAMPLING = !PolydiumMixinPlugin.isDisabled(polydium$DESCRIPTOR_WRITE) && !PolydiumMixinPlugin.standsDown(polydium$DESCRIPTOR_WRITE);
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
    private VkCommandBuffer commandBuffer() {
        throw new AssertionError();
    }

    @Override
    public VkCommandBuffer polydium$commandBuffer() {
        return this.commandBuffer();
    }

    @Override
    public void polydium$general(GpuTexture texture) {
        this.polydium$deferral.toGeneral(texture, false);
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

    //? if < 26.4 {
    /*@Override
    public boolean polydium$dynamicRendering() {
        return ((VulkanLegacyDevice) this.device).polydium$dynamicRendering();
    }

    @SuppressWarnings("NullAway") // a render pass only begins while a command buffer is recording
    @Override
    public void polydium$beginLegacyRenderPass(MemoryStack stack, RenderPassDescriptor descriptor, VkRect2D renderArea) {
        VulkanLegacyRendering.beginRenderPass(this.device, (VulkanCommandEncoder) (Object) this, this.currentCommandBuffer, descriptor, renderArea);
    }

    @Override
    public boolean polydium$readOnlySampling() {
        return polydium$READ_ONLY_SAMPLING;
    }

    @Override
    public int polydium$sampledLayout(GpuTexture texture) {
        return this.polydium$deferral.sampledLayout(texture);
    }
    *///?}

    @WrapOperation(method = "submitRenderPass", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanCommandEncoder;memoryBarrier(Lorg/lwjgl/system/MemoryStack;)V"))
    private void polydium$passEndBarrier(VulkanCommandEncoder encoder, MemoryStack stack, Operation<Void> original) {
        if (!VulkanDeferral.narrowPassEndBarrier(this.commandBuffer(), stack)) {
            original.call(encoder, stack);
        }
    }

    @Inject(method = "commandBuffer", at = @At("HEAD"))
    private void polydium$flushBeforeCommand(CallbackInfoReturnable<VkCommandBuffer> cir) {
        this.polydium$deferral.flushBeforeCommand();
    }

    @Inject(method = "endCommandBuffer", at = @At("HEAD"))
    private void polydium$flushBeforeEnd(CallbackInfo ci) {
        this.polydium$deferral.flushBeforeEnd();
    }

    @WrapWithCondition(method = "clearDepthTexture", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanCommandEncoder;clearDepthTextureUnsynced(Lorg/lwjgl/system/MemoryStack;Lcom/mojang/renderpearl/api/textures/GpuTexture;D)V"))
    private boolean polydium$deferDepthClear(VulkanCommandEncoder encoder, MemoryStack stack, GpuTexture depthTexture, double clearDepth) {
        this.polydium$deferral.deferDepthClear(depthTexture, clearDepth);
        return false;
    }

    @WrapWithCondition(method = {"clearColorTexture", "clearColorAndDepthTextures(Lcom/mojang/renderpearl/api/textures/GpuTexture;Lorg/joml/Vector4fc;Lcom/mojang/renderpearl/api/textures/GpuTexture;D)V"}, at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanCommandEncoder;clearColorTextureUnsynced(Lorg/lwjgl/system/MemoryStack;Lcom/mojang/renderpearl/api/textures/GpuTexture;Lorg/joml/Vector4fc;)V"))
    private boolean polydium$deferColorClear(VulkanCommandEncoder encoder, MemoryStack stack, GpuTexture colorTexture, Vector4fc clearColor) {
        this.polydium$deferral.deferColorClear(colorTexture, clearColor);
        return false;
    }

    @WrapWithCondition(method = "clearColorAndDepthTextures(Lcom/mojang/renderpearl/api/textures/GpuTexture;Lorg/joml/Vector4fc;Lcom/mojang/renderpearl/api/textures/GpuTexture;D)V", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanCommandEncoder;clearDepthTextureUnsynced(Lorg/lwjgl/system/MemoryStack;Lcom/mojang/renderpearl/api/textures/GpuTexture;D)V"))
    private boolean polydium$deferPairedDepthClear(VulkanCommandEncoder encoder, MemoryStack stack, GpuTexture depthTexture, double clearDepth) {
        this.polydium$deferral.deferPairedDepthClear(depthTexture, clearDepth);
        return false;
    }

    @WrapWithCondition(method = {"clearColorTexture", "clearDepthTexture", "clearColorAndDepthTextures(Lcom/mojang/renderpearl/api/textures/GpuTexture;Lorg/joml/Vector4fc;Lcom/mojang/renderpearl/api/textures/GpuTexture;D)V"}, at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanCommandEncoder;memoryBarrier(Lorg/lwjgl/system/MemoryStack;)V"))
    private boolean polydium$deferClearBarrier(VulkanCommandEncoder encoder, MemoryStack stack) {
        return IrisShaders.packInUse();
    }

    @Inject(method = {"writeToTexture*", "copyBufferToTexture", "copyTextureToBuffer*"}, at = @At("HEAD"))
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

    @ModifyVariable(method = "createRenderPass", at = @At("HEAD"), argsOnly = true)
    private RenderPassDescriptor polydium$clearOnLoad(RenderPassDescriptor descriptor) {
        return this.polydium$deferral.clearOnLoad(descriptor);
    }

    @AllowInjector.OriginalCall(reason = "The open pass goes on, so hooks for starting one must not run")
    @WrapMethod(method = "createRenderPass")
    private RenderPassBackend polydium$continueSuspendedPass(RenderPassDescriptor descriptor, Operation<RenderPassBackend> original) {
        VulkanRenderPass pass = this.polydium$deferral.continueSuspendedPass(descriptor);
        return pass != null ? pass : original.call(descriptor);
    }

    //? if < 26.4 {
    /*@WrapOperation(method = "createRenderPass", at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/KHRDynamicRendering;vkCmdBeginRenderingKHR(Lorg/lwjgl/vulkan/VkCommandBuffer;Lorg/lwjgl/vulkan/VkRenderingInfo;)V"))
    private void polydium$attachmentLayouts(VkCommandBuffer commandBuffer, VkRenderingInfo renderingInfo, Operation<Void> original, RenderPassDescriptor descriptor) {
        if (this.polydium$dynamicRendering()) {
            this.polydium$deferral.beginRendering(commandBuffer, renderingInfo, descriptor);
        }
        original.call(commandBuffer, renderingInfo);
    }
    *///?}

    @Inject(method = "createRenderPass", at = @At("RETURN"))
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

    @WrapWithCondition(method = {"writeToBuffer", "copyToBuffer"}, at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanCommandEncoder;memoryBarrier(Lorg/lwjgl/system/MemoryStack;)V"))
    private boolean polydium$deferUploadBarrier(VulkanCommandEncoder encoder, MemoryStack stack) {
        this.polydium$deferral.deferUploadBarrier();
        return false;
    }
}
//?}
