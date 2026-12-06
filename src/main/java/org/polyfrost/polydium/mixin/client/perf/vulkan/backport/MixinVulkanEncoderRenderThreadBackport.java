package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.textures.GpuTexture;
import org.joml.Vector4fc;
import org.polyfrost.polydium.client.perf.RenderThreadCommands;
import org.polyfrost.polydium.vulkan.VulkanCommandEncoder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.ByteBuffer;

@Mixin(value = VulkanCommandEncoder.class, remap = false)
public abstract class MixinVulkanEncoderRenderThreadBackport {
    @Inject(method = "submit", at = @At("TAIL"))
    private void polydium$recordOffThreadTransfers(CallbackInfo ci) {
        RenderThreadCommands.flush();
    }

    @WrapMethod(method = "/^clearColorTexture$/ desc=/Vector4fc;\\)V$/")
    private void polydium$clearColor(GpuTexture colorTexture, Vector4fc clearColor, Operation<Void> original) {
        if (RenderThreadCommands.offRenderThread())
            RenderThreadCommands.defer(() -> original.call(colorTexture, clearColor));
        else
            original.call(colorTexture, clearColor);
    }

    @WrapMethod(method = "/^clearColorAndDepthTextures$/ desc=/Vector4fc;L[^;]+;D\\)V$/")
    private void polydium$clearColorAndDepth(GpuTexture colorTexture, Vector4fc clearColor, GpuTexture depthTexture, double clearDepth, Operation<Void> original) {
        if (RenderThreadCommands.offRenderThread())
            RenderThreadCommands.defer(() -> original.call(colorTexture, clearColor, depthTexture, clearDepth));
        else
            original.call(colorTexture, clearColor, depthTexture, clearDepth);
    }

    @WrapMethod(method = "/^clearColorAndDepthTextures$/ desc=/Vector4fc;L[^;]+;DIIII\\)V$/")
    private void polydium$clearColorAndDepthRegion(GpuTexture colorTexture, Vector4fc clearColor, GpuTexture depthTexture, double clearDepth, int regionX, int regionY, int regionWidth, int regionHeight, Operation<Void> original) {
        if (RenderThreadCommands.offRenderThread())
            RenderThreadCommands.defer(() -> original.call(colorTexture, clearColor, depthTexture, clearDepth, regionX, regionY, regionWidth, regionHeight));
        else
            original.call(colorTexture, clearColor, depthTexture, clearDepth, regionX, regionY, regionWidth, regionHeight);
    }

    @WrapMethod(method = "clearDepthTexture")
    private void polydium$clearDepth(GpuTexture depthTexture, double clearDepth, Operation<Void> original) {
        if (RenderThreadCommands.offRenderThread())
            RenderThreadCommands.defer(() -> original.call(depthTexture, clearDepth));
        else
            original.call(depthTexture, clearDepth);
    }

    @WrapMethod(method = "writeToBuffer")
    private void polydium$writeToBuffer(GpuBufferSlice destination, ByteBuffer data, Operation<Void> original) {
        if (RenderThreadCommands.offRenderThread())
            RenderThreadCommands.defer(data, copy -> original.call(destination, copy));
        else
            original.call(destination, data);
    }

    @WrapMethod(method = "copyToBuffer")
    private void polydium$copyToBuffer(GpuBufferSlice source, GpuBufferSlice target, Operation<Void> original) {
        if (RenderThreadCommands.offRenderThread())
            RenderThreadCommands.defer(() -> original.call(source, target));
        else
            original.call(source, target);
    }

    @WrapMethod(method = "/^writeToTexture$/ desc=/IIIIIIII\\)V$/")
    private void polydium$writeImage(GpuTexture destination, NativeImage source, int mipLevel, int depthOrLayer, int destX, int destY, int width, int height, int sourceX, int sourceY, Operation<Void> original) {
        if (RenderThreadCommands.offRenderThread())
            RenderThreadCommands.defer(source, copy -> original.call(destination, copy, mipLevel, depthOrLayer, destX, destY, width, height, sourceX, sourceY));
        else
            original.call(destination, source, mipLevel, depthOrLayer, destX, destY, width, height, sourceX, sourceY);
    }

    @WrapMethod(method = "/^writeToTexture$/ desc=/ByteBuffer;IIIIII\\)V$/")
    private void polydium$writeBytes(GpuTexture destination, ByteBuffer source, int mipLevel, int depthOrLayer, int destX, int destY, int width, int height, Operation<Void> original) {
        if (RenderThreadCommands.offRenderThread())
            RenderThreadCommands.defer(source, copy -> original.call(destination, copy, mipLevel, depthOrLayer, destX, destY, width, height));
        else
            original.call(destination, source, mipLevel, depthOrLayer, destX, destY, width, height);
    }

    @WrapMethod(method = "/^writeToTexture$/ desc=/ByteBuffer;L[^;]+;IIIIII\\)V$/")
    private void polydium$writeFormattedBytes(GpuTexture destination, ByteBuffer source, NativeImage.Format format, int mipLevel, int depthOrLayer, int destX, int destY, int width, int height, Operation<Void> original) {
        if (RenderThreadCommands.offRenderThread())
            RenderThreadCommands.defer(source, copy -> original.call(destination, copy, format, mipLevel, depthOrLayer, destX, destY, width, height));
        else
            original.call(destination, source, format, mipLevel, depthOrLayer, destX, destY, width, height);
    }

    @WrapMethod(method = "copyBufferToTexture")
    private void polydium$copyBufferToTexture(GpuBufferSlice source, int sourceX, int sourceY, int sourceWidth, int sourceHeight, GpuTexture destination, int destinationX, int destinationY, int copyWidth, int copyHeight, int mipLevel, int arrayLayer, Operation<Void> original) {
        if (RenderThreadCommands.offRenderThread())
            RenderThreadCommands.defer(() -> original.call(source, sourceX, sourceY, sourceWidth, sourceHeight, destination, destinationX, destinationY, copyWidth, copyHeight, mipLevel, arrayLayer));
        else
            original.call(source, sourceX, sourceY, sourceWidth, sourceHeight, destination, destinationX, destinationY, copyWidth, copyHeight, mipLevel, arrayLayer);
    }

    @WrapMethod(method = "/^copyTextureToBuffer$/ desc=/Runnable;I\\)V$/")
    private void polydium$copyMipToBuffer(GpuTexture source, GpuBuffer destination, long offset, Runnable callback, int mipLevel, Operation<Void> original) {
        if (RenderThreadCommands.offRenderThread())
            RenderThreadCommands.defer(() -> original.call(source, destination, offset, callback, mipLevel));
        else
            original.call(source, destination, offset, callback, mipLevel);
    }

    @WrapMethod(method = "/^copyTextureToBuffer$/ desc=/Runnable;IIIII\\)V$/")
    private void polydium$copyRegionToBuffer(GpuTexture source, GpuBuffer destination, long offset, Runnable callback, int mipLevel, int x, int y, int width, int height, Operation<Void> original) {
        if (RenderThreadCommands.offRenderThread())
            RenderThreadCommands.defer(() -> original.call(source, destination, offset, callback, mipLevel, x, y, width, height));
        else
            original.call(source, destination, offset, callback, mipLevel, x, y, width, height);
    }

    @WrapMethod(method = "copyTextureToTexture")
    private void polydium$copyTextureToTexture(GpuTexture source, GpuTexture destination, int mipLevel, int destX, int destY, int sourceX, int sourceY, int width, int height, Operation<Void> original) {
        if (RenderThreadCommands.offRenderThread())
            RenderThreadCommands.defer(() -> original.call(source, destination, mipLevel, destX, destY, sourceX, sourceY, width, height));
        else
            original.call(source, destination, mipLevel, destX, destY, sourceX, sourceY, width, height);
    }
}
