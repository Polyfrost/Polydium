package org.polyfrost.polydium.early;

import com.bawnorton.mixinsquared.api.MixinCanceller;

import java.util.List;

public final class LunarMixinCheck implements MixinCanceller {
    @Override
    public boolean shouldCancel(List<String> targets, String mixinClassName) {
        if (LunarGuard.lunarClass(mixinClassName))
            throw new IllegalStateException(LunarGuard.MESSAGE);
        return false;
    }
}
