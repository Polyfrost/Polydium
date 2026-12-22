package org.polyfrost.polydium.mixin.client.perf.xaero;

//? if >= 26.3 {
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Pseudo
@Mixin(targets = "xaero.lib.client.graphics.XaeroBufferProvider", remap = false)
public abstract class MixinXaeroLibEmptyBatch {
    @Shadow
    @Final
    private Map<?, ?> usedDraws;

    @Inject(method = "endBatch()V", at = @At("HEAD"), cancellable = true, remap = false, require = 0, expect = 0)
    private void polydium$skipEmptyPass(CallbackInfo ci) {
        if (this.usedDraws.isEmpty()) {
            ci.cancel();
        }
    }
}
//?}
