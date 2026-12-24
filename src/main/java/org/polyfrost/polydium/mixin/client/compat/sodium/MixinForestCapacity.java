package org.polyfrost.polydium.mixin.client.compat.sodium;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.tree.RemovableMultiForest", remap = false)
public abstract class MixinForestCapacity {
    @Unique
    private static final float polydium$MAX_PRESIZE_DISTANCE = 16384;

    @ModifyVariable(method = "getCapacity(F)I", at = @At("HEAD"), argsOnly = true, require = 0)
    private static float polydium$preventCapacityOverflow(float buildDistance) {
        return Math.min(buildDistance, polydium$MAX_PRESIZE_DISTANCE);
    }
}
