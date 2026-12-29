package org.polyfrost.polydium.mixin.client.compat.sspb;

//? if sodium && >= 1.21.11 {
import net.caffeinemc.mods.sodium.client.model.light.smooth.SmoothLightPipeline;
import org.polyfrost.polydium.compat.SspbVanillaCalc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SmoothLightPipeline.class, remap = false)
public abstract class MixinSspbVanillaCalcInit implements SspbVanillaCalc {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void polydium$initSspbVanillaCalc(CallbackInfo ci) {
        sspb$initVanillaCalc();
    }
}
//?}
