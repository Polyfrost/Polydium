package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.polyfrost.polydium.client.perf.ItemMeshes;
import org.polyfrost.polydium.client.perf.ModelInstancing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FeatureRenderDispatcher.class)
public abstract class MixinModelInstancingDispatcher {
    @Inject(method = "prepareFrameWithContext", at = @At("HEAD"))
    private void polydium$beginInstancing(CallbackInfoReturnable<FeatureRenderDispatcher.PreparedFrame> cir) {
        ModelInstancing.beginPrepare();
        ItemMeshes.beginPrepare();
    }

    @Inject(method = "prepareFrameWithContext", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/StagedVertexBuffer;upload()V"))
    private void polydium$uploadInstances(CallbackInfoReturnable<FeatureRenderDispatcher.PreparedFrame> cir) {
        ModelInstancing.endPrepare();
        ItemMeshes.endPrepare();
    }
}
//?}
