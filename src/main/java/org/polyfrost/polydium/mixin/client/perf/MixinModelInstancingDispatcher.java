package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.polyfrost.polydium.client.perf.ModelInstancing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if >= 26.2 {
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?} else
/*import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;*/

@Mixin(FeatureRenderDispatcher.class)
public abstract class MixinModelInstancingDispatcher {
    //? if >= 26.2 {
    @Inject(method = "prepareFrameWithContext", at = @At("HEAD"))
    private void polydium$beginInstancing(CallbackInfoReturnable<FeatureRenderDispatcher.PreparedFrame> cir) {
        ModelInstancing.beginPrepare();
    }

    @Inject(method = "prepareFrameWithContext", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/StagedVertexBuffer;upload()V"))
    private void polydium$uploadInstances(CallbackInfoReturnable<FeatureRenderDispatcher.PreparedFrame> cir) {
        ModelInstancing.endPrepare();
    }
    //?} else {
    /*@Inject(method = /^? if >= 26.1 {^/"renderSolidFeatures"/^?} else {^//^"renderAllFeatures"^//^?}^/, at = @At("HEAD"))
    private void polydium$beginInstancing(CallbackInfo ci) {
        ModelInstancing.beginPrepare();
    }

    @Inject(method = /^? if >= 26.1 {^/"renderSolidFeatures"/^?} else {^//^"renderAllFeatures"^//^?}^/, at = @At("RETURN"))
    private void polydium$endInstancing(CallbackInfo ci) {
        ModelInstancing.endPrepare();
    }
    *///?}
}
//?}
