package org.polyfrost.polydium.mixin.client.compat.optigui;

import kotlin.Pair;
import org.polyfrost.polydium.compat.OptiGuiIniTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

@Pseudo
@Mixin(targets = "opekope2.optigui.resource.OptiGuiFilterLoader$FilterData", remap = false)
public abstract class MixinOptiGuiIniFilter {
    @Shadow
    public abstract Set<?> getReplaceableTextures();

    @Inject(method = "getRawSelectorData", at = @At("RETURN"), cancellable = true, require = 0)
    private void polydium$defaultInteractionTexture(CallbackInfoReturnable<Iterable<Pair<String, String>>> cir) {
        cir.setReturnValue(OptiGuiIniTexture.withDefault(cir.getReturnValue(), this.getReplaceableTextures()));
    }
}
