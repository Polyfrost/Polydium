package org.polyfrost.polydium.compat;

import com.bawnorton.mixinsquared.api.MixinCanceller;

import java.util.List;

/**
 * Very Many Players overwrites {@code ChunkMap.tick()} at a higher mixin priority than VexBot's hooks into it. Mixin
 * refuses such hooks with an error, which stops every world from loading. The overwrite has none of the calls VexBot
 * wraps, so nothing is lost without them.
 */
@SuppressWarnings("PreferKotlin") // cancels a VexBot mixin while Mixin reads its config
public final class VexBotTrackerRounds implements MixinCanceller {
    private static final String VEXBOT_MIXIN = "vexbot.fakeplayer.mixin.TrackerRoundsMixin";

    @Override
    public boolean shouldCancel(List<String> targetClassNames, String mixinClassName) {
        return mixinClassName.equals(VEXBOT_MIXIN) && Mods.loaded("vmp") && overwritesTick();
    }

    private static boolean overwritesTick() {
        try {
            return Class.forName("com.ishland.vmp.common.config.Config").getField("USE_OPTIMIZED_ENTITY_TRACKING").getBoolean(null);
        } catch (ReflectiveOperationException | LinkageError e) {
            return true;
        }
    }
}
