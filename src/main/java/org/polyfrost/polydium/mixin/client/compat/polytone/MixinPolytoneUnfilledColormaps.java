package org.polyfrost.polydium.mixin.client.compat.polytone;

import org.polyfrost.polydium.compat.PolytoneMissingColormaps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.mehvahdjukaar.polytone.content.colormap.ColormapsManager", remap = false)
public abstract class MixinPolytoneUnfilledColormaps {
    @Inject(method = "add", at = @At(value = "NEW", target = "java/lang/IllegalStateException", remap = false), cancellable = true, remap = false, require = 0)
    private void polydium$keepUnfilled(@Coerce Object id, @Coerce Object colormap, CallbackInfo ci) {
        PolytoneMissingColormaps.add(colormap);
        ci.cancel();
    }

    @Inject(method = "applyWithLevel", at = @At("HEAD"), remap = false, require = 0)
    private void polydium$fillMissing(CallbackInfo ci) {
        PolytoneMissingColormaps.fillAll();
    }

    @Inject(method = "resetWithLevel", at = @At("HEAD"), remap = false, require = 0)
    private void polydium$clearMissing(CallbackInfo ci) {
        PolytoneMissingColormaps.clear();
    }
}
