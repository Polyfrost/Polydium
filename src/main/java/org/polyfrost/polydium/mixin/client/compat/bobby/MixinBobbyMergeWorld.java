package org.polyfrost.polydium.mixin.client.compat.bobby;

import org.polyfrost.polydium.compat.BobbyMergeTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(targets = "de.johni0702.minecraft.bobby.Worlds$World", remap = false)
public abstract class MixinBobbyMergeWorld implements BobbyMergeTarget {
    @Unique
    private int polydium$mergeTarget = NONE;

    @Override
    public int polydium$getMergeTarget() {
        return this.polydium$mergeTarget;
    }

    @Override
    public void polydium$setMergeTarget(int target) {
        this.polydium$mergeTarget = target;
    }
}
