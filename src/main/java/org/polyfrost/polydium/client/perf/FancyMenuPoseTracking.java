package org.polyfrost.polydium.client.perf;

import com.bawnorton.mixinsquared.api.MixinCanceller;
//? if >= 1.21.11
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;

import java.util.List;

/**
 * FancyMenu tracks scale, rotation and translation on every PoseStack in the game. The GUI draws with a Matrix3x2fStack
 * since 1.21.11, which FancyMenu tracks separately, so nothing reads the PoseStack values there.
 */
public final class FancyMenuPoseTracking implements MixinCanceller {
    private static final String POSE_STACK_MIXIN = "de.keksuccino.fancymenu.mixin.mixins.common.client.MixinPoseStack";

    @Override
    public boolean shouldCancel(List<String> targetClassNames, String mixinClassName) {
        //? if >= 1.21.11 {
        return mixinClassName.equals(POSE_STACK_MIXIN) && !PolydiumMixinPlugin.isDisabled("FancyMenuPoseTracking");
        //?} else
        /*return false;*/
    }
}
