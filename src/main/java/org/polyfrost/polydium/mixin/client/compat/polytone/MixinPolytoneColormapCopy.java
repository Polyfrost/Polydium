package org.polyfrost.polydium.mixin.client.compat.polytone;

import org.polyfrost.polydium.compat.PolytoneMissingColormaps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.mehvahdjukaar.polytone.content.colormap.Colormap", remap = false)
public abstract class MixinPolytoneColormapCopy {
    @Inject(method = "makeConcurrent()Lnet/mehvahdjukaar/polytone/content/colormap/Colormap;", at = @At("RETURN"), remap = false, require = 0)
    private void polydium$trackCopy(CallbackInfoReturnable<Object> cir) {
        if (PolytoneMissingColormaps.contains(this)) {
            PolytoneMissingColormaps.add(cir.getReturnValue());
        }
    }
}
