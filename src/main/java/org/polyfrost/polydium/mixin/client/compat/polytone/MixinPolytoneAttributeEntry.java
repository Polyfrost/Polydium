package org.polyfrost.polydium.mixin.client.compat.polytone;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.datafixers.util.Either;
import org.polyfrost.polydium.compat.PolytoneMissingColormaps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {
    "net.mehvahdjukaar.polytone.common.attributes.EnvAttrEntryCodecs",
    "net.mehvahdjukaar.polytone.common.attributes.EnvironmentAttributeMapMod"
}, remap = false)
public abstract class MixinPolytoneAttributeEntry {
    @Inject(method = {"createEntry", "entryFromSupplier"}, at = @At("HEAD"), remap = false, require = 0)
    private static void polydium$fillBeforeSample(CallbackInfoReturnable<Object> cir, @Local(argsOnly = true) Either<?, ?> argument) {
        if (argument.right().isPresent()) {
            PolytoneMissingColormaps.fillAll();
        }
    }
}
