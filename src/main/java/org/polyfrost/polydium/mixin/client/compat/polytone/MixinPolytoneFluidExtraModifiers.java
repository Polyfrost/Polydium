package org.polyfrost.polydium.mixin.client.compat.polytone;

import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.mehvahdjukaar.polytone.content.fluid.FluidPropertiesManager", remap = false)
public abstract class MixinPolytoneFluidExtraModifiers {
    @Shadow
    private Map<?, ?> extraModifiers;
    @Shadow
    private Map<?, ?> extraImages;

    @Inject(method = "<init>", at = @At("RETURN"), remap = false)
    private void polydium$initExtras(CallbackInfo ci) {
        extraModifiers = Map.of();
        extraImages = Map.of();
    }

    @Inject(method = "resetWithLevel", at = @At("HEAD"), remap = false)
    private void polydium$resetExtras(boolean logOff, CallbackInfo ci) {
        extraModifiers = Map.of();
        extraImages = Map.of();
    }
}
