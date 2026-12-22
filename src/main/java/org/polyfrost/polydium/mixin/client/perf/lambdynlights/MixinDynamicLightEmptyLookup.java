package org.polyfrost.polydium.mixin.client.perf.lambdynlights;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.DynamicLightSkip;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "dev.lambdaurora.lambdynlights.engine.DynamicLightingEngine", remap = false)
public abstract class MixinDynamicLightEmptyLookup {
    @Shadow(remap = false)
    public abstract int getLastEntryCount();

    // The count is written together with the entries the lookup reads, so a new light source ends the skip as soon as the lookup could find it
    @WrapMethod(method = "getDynamicLightLevel", remap = false, require = 0)
    private double polydium$inline$emptyLookup(BlockPos pos, Operation<Double> original) {
        if (PolydiumToggles.dynamicLightEmptySkip && getLastEntryCount() == 0) {
            if (!DynamicLightSkip.logged)
                DynamicLightSkip.log();
            return 0.0;
        }
        return original.call(pos);
    }
}
