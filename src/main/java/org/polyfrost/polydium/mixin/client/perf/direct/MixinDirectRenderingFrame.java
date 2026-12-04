package org.polyfrost.polydium.mixin.client.perf.direct;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.client.perf.DirectRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >= 26.2 {
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuSurface;
import com.mojang.renderpearl.api.textures.GpuTextureView;
//?}

@Mixin(Minecraft.class)
public abstract class MixinDirectRenderingFrame {
    //? if >= 26.3 {
    @Inject(method = "renderFrame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;render()V"))
    //?} else if >= 26.1 {
    /*@Inject(method = "renderFrame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;render(Lnet/minecraft/client/DeltaTracker;Z)V"))
    *///?} else if >= 1.21.5 {
    /*@Inject(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/CommandEncoder;clearColorAndDepthTextures(Lcom/mojang/renderpearl/api/textures/GpuTexture;ILcom/mojang/renderpearl/api/textures/GpuTexture;D)V"))
    *///?} else {
    /*@Inject(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;bindWrite(Z)V"))
    *///?}
    private void polydium$beginDirectFrame(CallbackInfo ci) {
        Minecraft minecraft = (Minecraft) (Object) this;
        boolean screenOpen = minecraft/*? if >= 26.2 {*/.gui.screen()/*?} else {*//*.screen*//*?}*/ != null;

        //? if >= 1.21.5 {
        RenderTarget main = minecraft/*? if >= 26.2 {*/.gameRenderer.mainRenderTarget()/*?} else {*//*.getMainRenderTarget()*//*?}*/;

        DirectRendering.beginFrame(screenOpen, main.getColorTexture(), main.getDepthTexture());
        //?} else {
        /*DirectRendering.beginFrame(screenOpen, null, null);
        *///?}
    }

    //? if >= 26.2 {
    @WrapOperation(method = "renderFrame", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/device/GpuSurface;blitFromTexture(Lcom/mojang/renderpearl/api/commands/CommandEncoder;Lcom/mojang/renderpearl/api/textures/GpuTextureView;)V"))
    private void polydium$endDirectFrame(GpuSurface surface, CommandEncoder encoder, GpuTextureView texture, Operation<Void> original) {
        // The surface refuses to present without this call, so the GL copy inside it is skipped instead.
        DirectRendering.endFrame();
        original.call(surface, encoder, texture);
    }
    //?} else if >= 26.1 {
    /*@WrapOperation(method = "renderFrame", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;blitToScreen()V"))
    private void polydium$skipWindowCopy(RenderTarget target, Operation<Void> original) {
        if (!DirectRendering.endFrame())
            original.call(target);
    }
    *///?} else if >= 1.21.5 {
    /*@WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;blitToScreen()V"))
    private void polydium$skipWindowCopy(RenderTarget target, Operation<Void> original) {
        if (!DirectRendering.endFrame())
            original.call(target);
    }
    *///?} else {
    /*@WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;blitToScreen(II)V"))
    private void polydium$skipWindowCopy(RenderTarget target, int width, int height, Operation<Void> original) {
        if (!DirectRendering.endFrame())
            original.call(target, width, height);
    }
    *///?}
}
