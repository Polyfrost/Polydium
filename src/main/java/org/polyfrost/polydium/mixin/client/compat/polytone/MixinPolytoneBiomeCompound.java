package org.polyfrost.polydium.mixin.client.compat.polytone;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.polyfrost.polydium.compat.PolytoneMissingColormaps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "net.mehvahdjukaar.polytone.content.colormap.BiomeCompoundColorGetter", remap = false)
public abstract class MixinPolytoneBiomeCompound {
    @WrapOperation(
            method = "/^lambda\\$static\\$/",
            at = @At(value = "INVOKE", target = "Lnet/mehvahdjukaar/polytone/content/colormap/IColorGetter;needsToFillTexture()Z", remap = false),
            remap = false, require = 0)
    private static boolean polydium$allowMissing(@Coerce Object getter, Operation<Boolean> original) {
        return original.call(getter) && !PolytoneMissingColormaps.contains(getter);
    }
}
