package org.polyfrost.polydium.mixin.client.compat.optigui;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import kotlin.Pair;
import org.polyfrost.polydium.compat.OptiGuiIniTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Set;

@Pseudo
@Mixin(targets = "opekope2.optigui.resource.OptiGuiFilterLoader$FilterData", remap = false)
public abstract class MixinOptiGuiIniFilter {
    @Shadow
    public abstract Set<?> getReplaceableTextures();

    @ModifyReturnValue(method = "getRawSelectorData", at = @At("RETURN"), require = 0)
    private Iterable<Pair<String, String>> polydium$defaultInteractionTexture(Iterable<Pair<String, String>> selectors) {
        return OptiGuiIniTexture.withDefault(selectors, this.getReplaceableTextures());
    }
}
