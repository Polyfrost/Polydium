package org.polyfrost.polydium.mixin.client.compat.flashback;

//? if >= 1.21.11 {
import net.minecraft.client.renderer.GameRenderer;
//? if >= 26.2 {
import net.minecraft.client.renderer.RenderBuffers;
//?} else
//import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class MixinExportRenderBuffersEndFrame {
    //? if >= 26.2 {
    @Shadow
    @Final
    private RenderBuffers renderBuffers;
    //?} else {
    /*@Shadow
    @Final
    private FeatureRenderDispatcher featureRenderDispatcher;
    *///?}

    @Unique
    private boolean polydium$endFramePending;

    @Inject(method = "render", at = @At("HEAD"))
    private void polydium$endSkippedFrame(CallbackInfo ci) {
        if (this.polydium$endFramePending) {
            //? if >= 26.2 {
            this.renderBuffers.endFrame();
            //?} else
            //this.featureRenderDispatcher.endFrame();
        }
        this.polydium$endFramePending = true;
    }

    //? if >= 26.2 {
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderBuffers;endFrame()V"))
    //?} else
    //@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher;endFrame()V"))
    private void polydium$frameEnded(CallbackInfo ci) {
        this.polydium$endFramePending = false;
    }
}
//?}
