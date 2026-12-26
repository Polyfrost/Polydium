package org.polyfrost.polydium.mixin.client.compat.gnetum;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Gnetum clears the depth of its cached HUD to 1.0, the near plane with reversed depth, so a hand cached there fails every depth test.
@Pseudo
@Mixin(targets = "me.decce.gnetum.Framebuffers", remap = false)
public abstract class MixinGnetumHandDepth {
    @Shadow(remap = false)
    public abstract void resize();

    @ModifyExpressionValue(method = "clear", at = @At(value = "CONSTANT", args = "doubleValue=1.0"), remap = false, require = 0)
    private double polydium$clearToFarPlane(double depth) {
        return 0.0;
    }

    // Gnetum resizes only once the HUD renders, after the hand has already drawn into its buffer beside a main target of the new size.
    @Inject(method = "bind", at = @At("HEAD"), remap = false, require = 0)
    private void polydium$resizeBeforeBind(CallbackInfo ci) {
        this.resize();
    }
}
//?}
