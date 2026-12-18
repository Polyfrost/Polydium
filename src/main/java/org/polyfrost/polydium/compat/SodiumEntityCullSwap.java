package org.polyfrost.polydium.compat;

import com.bawnorton.mixinsquared.api.MixinCanceller;
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;

import java.util.List;

public final class SodiumEntityCullSwap implements MixinCanceller {
    private static final String SODIUM_MIXIN = "net.caffeinemc.mods.sodium.mixin.features.render.entity.cull.EntityRendererMixin";
    private static final String REPLACEMENT = "org.polyfrost.polydium.mixin.client.perf.sodium.MixinSodiumEntityCull";

    @Override
    public boolean shouldCancel(List<String> targetClassNames, String mixinClassName) {
        //? if >= 26.3 {
        return mixinClassName.equals(SODIUM_MIXIN) && PolydiumMixinPlugin.SODIUM_PERF && !PolydiumMixinPlugin.isDisabled(REPLACEMENT);
        //?} else
        /*return false;*/
    }
}
