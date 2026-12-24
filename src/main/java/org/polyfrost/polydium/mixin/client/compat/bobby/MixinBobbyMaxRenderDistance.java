package org.polyfrost.polydium.mixin.client.compat.bobby;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "de.johni0702.minecraft.bobby.BobbyConfig", remap = false)
public abstract class MixinBobbyMaxRenderDistance {
    @Unique
    private static final int polydium$LIMIT = 512;

    @ModifyReturnValue(method = "getMaxRenderDistance", at = @At("RETURN"), require = 0)
    private int polydium$limit(int maxRenderDistance) {
        return Math.min(maxRenderDistance, polydium$LIMIT);
    }
}
