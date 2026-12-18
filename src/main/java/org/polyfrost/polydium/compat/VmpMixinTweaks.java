package org.polyfrost.polydium.compat;

import com.bawnorton.mixinsquared.api.MixinCanceller;

import java.util.List;

public final class VmpMixinTweaks implements MixinCanceller {
    // Skips the first zero-movement Entity.move after the bounding box changed, but move also clears the
    // cobweb slowdown. A teleport that zeroes velocity keeps it for an extra tick, which anticheats flag.
    private static final String ZERO_VELOCITY_MOVE = "com.ishland.vmp.mixins.entity.move_zero_velocity.MixinEntity";

    @Override
    public boolean shouldCancel(List<String> targetClassNames, String mixinClassName) {
        return mixinClassName.equals(ZERO_VELOCITY_MOVE);
    }
}
