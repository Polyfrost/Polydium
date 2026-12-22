package org.polyfrost.polydium.mixin.client.perf.capes;

//? if >= 1.21.11 {
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Capes builds the same two texture ids from the player's UUID on every skin lookup
@Pseudo
@Mixin(targets = "me.cael.capes.handler.PlayerHandler", remap = false)
public abstract class MixinCapesStillCape {
    @Shadow(remap = false)
    private boolean hasAnimatedCape;

    @Unique
    private Object polydium$stillCape;

    @Inject(method = "getCape", at = @At("HEAD"), cancellable = true, remap = false, require = 0, expect = 0)
    private void polydium$reuseStillCape(CallbackInfoReturnable<Object> cir) {
        if (!this.hasAnimatedCape && this.polydium$stillCape != null) {
            cir.setReturnValue(this.polydium$stillCape);
        }
    }

    @Inject(method = "getCape", at = @At("RETURN"), remap = false, require = 0, expect = 0)
    private void polydium$keepStillCape(CallbackInfoReturnable<Object> cir) {
        if (!this.hasAnimatedCape) {
            this.polydium$stillCape = cir.getReturnValue();
        }
    }
}
//?}
