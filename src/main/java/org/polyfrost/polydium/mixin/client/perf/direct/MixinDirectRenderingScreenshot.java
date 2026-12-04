package org.polyfrost.polydium.mixin.client.perf.direct;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import org.polyfrost.polydium.client.perf.DirectRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >= 1.21.5 {
import com.mojang.blaze3d.platform.NativeImage;
//?} else {
/*import java.io.File;
import net.minecraft.network.chat.Component;
*///?}

@Mixin(Screenshot.class)
public abstract class MixinDirectRenderingScreenshot {
    //? if >= 1.21.8 {
    @Inject(method = "takeScreenshot(Lcom/mojang/blaze3d/pipeline/RenderTarget;ILjava/util/function/Consumer;)V", at = @At("HEAD"), cancellable = true)
    private static void polydium$deferScreenshot(RenderTarget target, int downscale, Consumer<NativeImage> callback, CallbackInfo ci) {
        if (polydium$isMain(target) && DirectRendering.mustDeferRead()) {
            DirectRendering.runAfterOffscreenFrame(() -> Screenshot.takeScreenshot(target, downscale, callback));
            ci.cancel();
        }
    }
    //?} else if >= 1.21.5 {
    /*@Inject(method = "takeScreenshot", at = @At("HEAD"), cancellable = true)
    private static void polydium$deferScreenshot(RenderTarget target, Consumer<NativeImage> callback, CallbackInfo ci) {
        if (polydium$isMain(target) && DirectRendering.mustDeferRead()) {
            DirectRendering.runAfterOffscreenFrame(() -> Screenshot.takeScreenshot(target, callback));
            ci.cancel();
        }
    }
    *///?} else {
    /*@Inject(method = "_grab", at = @At("HEAD"), cancellable = true)
    private static void polydium$deferScreenshot(File gameDirectory, String name, RenderTarget target, Consumer<Component> callback, CallbackInfo ci) {
        if (polydium$isMain(target) && DirectRendering.mustDeferRead()) {
            DirectRendering.runAfterOffscreenFrame(() -> Screenshot.grab(gameDirectory, name, target, callback));
            ci.cancel();
        }
    }
    *///?}

    @Unique
    private static boolean polydium$isMain(RenderTarget target) {
        return target == Minecraft.getInstance()/*? if >= 26.2 {*/.gameRenderer.mainRenderTarget()/*?} else {*//*.getMainRenderTarget()*//*?}*/;
    }
}
