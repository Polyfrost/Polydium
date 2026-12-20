package org.polyfrost.polydium.mixin.client.compat.gnetum;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// Gnetum clears the depth of its cached HUD to 1.0, the near plane with reversed depth, so a hand cached there fails every depth test.
@Pseudo
@Mixin(targets = "me.decce.gnetum.Framebuffers", remap = false)
public class MixinGnetumHandDepth {
    @ModifyExpressionValue(method = "clear", at = @At(value = "CONSTANT", args = "doubleValue=1.0"), remap = false, require = 0)
    private double polydium$clearToFarPlane(double depth) {
        return 0.0;
    }
}
//?}
