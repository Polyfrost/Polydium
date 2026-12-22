package org.polyfrost.polydium.compat;

import com.bawnorton.mixinsquared.api.MixinCanceller;
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;

import java.util.List;
import java.util.Set;

// Respackopts and Pack Folders both redirect the pack watcher's pollEvents call, and only one redirect can apply.
public final class RespackoptsWatcherSwap implements MixinCanceller {
    private static final Set<String> RESPACKOPTS_MIXINS = Set.of(
            "io.gitlab.jfronny.respackopts.mixin.PackScreenMixin",
            "io.gitlab.jfronny.respackopts.mixin.PackSelectionScreen$WatcherMixin",
            "dev.jfronny.respackopts.mixin.PackSelectionScreen$WatcherMixin"
    );

    // Respackopts wraps the call instead of redirecting it from 26.3 on
    //? if < 26.3 {
    /*public static final boolean ACTIVE = Mods.loaded("respackopts") && Mods.loaded("pack_folder")
            && !PolydiumMixinPlugin.isDisabled("org.polyfrost.polydium.mixin.client.compat.respackopts.MixinPackWatcherIgnoreRpo");
    *///?} else
    public static final boolean ACTIVE = false;

    @Override
    public boolean shouldCancel(List<String> targetClassNames, String mixinClassName) {
        return ACTIVE && RESPACKOPTS_MIXINS.contains(mixinClassName);
    }
}
