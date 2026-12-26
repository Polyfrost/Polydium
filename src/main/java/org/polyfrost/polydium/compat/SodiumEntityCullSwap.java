package org.polyfrost.polydium.compat;

import com.bawnorton.mixinsquared.api.MixinCanceller;
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;

import java.util.List;

@SuppressWarnings("PreferKotlin") // cancels Sodium mixins while Mixin reads their configs
public final class SodiumEntityCullSwap implements MixinCanceller {
    private static final String SODIUM_MIXIN = "net.caffeinemc.mods.sodium.mixin.features.render.entity.cull.EntityRendererMixin";

    @Override
    public boolean shouldCancel(List<String> targetClassNames, String mixinClassName) {
        return PolydiumMixinPlugin.SODIUM_ENTITY_CULL_SWAP && mixinClassName.equals(SODIUM_MIXIN);
    }
}
