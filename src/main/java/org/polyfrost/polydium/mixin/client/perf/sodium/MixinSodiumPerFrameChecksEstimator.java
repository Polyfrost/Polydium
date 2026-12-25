package org.polyfrost.polydium.mixin.client.perf.sodium;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.estimation.Estimator", remap = false)
public abstract class MixinSodiumPerFrameChecksEstimator {
    @Unique
    private boolean polydium$hasNewData;

    @Inject(method = "addData", at = @At("HEAD"))
    private void polydium$markNewData(CallbackInfo ci) {
        this.polydium$hasNewData = true;
    }

    @Inject(method = "updateModels", at = @At("HEAD"), cancellable = true)
    private void polydium$skipIdleUpdate(CallbackInfo ci) {
        if (!this.polydium$hasNewData) {
            ci.cancel();
        }
        this.polydium$hasNewData = false;
    }
}
