package org.polyfrost.polydium.mixin.client.perf.ixeris;

//? if >= 26.3 {
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "me.decce.ixeris.core.sdl.SdlEventHandler", remap = false)
public abstract class MixinIxerisTextInputWake {
    @Shadow
    private volatile boolean requestedSetTextInputArea;

    @Inject(method = "updateTextInputArea", at = @At("HEAD"), cancellable = true, remap = false, require = 0, expect = 0)
    private void polydium$skipEmptyWake(CallbackInfo ci) {
        if (!this.requestedSetTextInputArea) {
            ci.cancel();
        }
    }
}
//?}
