package org.polyfrost.polydium.mixin.client.perf.lambdynlights;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "dev.lambdaurora.lambdynlights.engine.DynamicLightingEngine", remap = false)
public abstract class MixinDynamicLightEmptyLookup {
    @Shadow(remap = false)
    public abstract int getLastEntryCount();

    // The count is written together with the entries the lookup reads, so a new light source ends the skip as soon as the lookup could find it
    @AllowInjector.OriginalCall(reason = "Runs for every block light lookup; no known mod hooks it")
    @WrapMethod(method = "getDynamicLightLevel", remap = false, require = 0)
    private double polydium$inline$emptyLookup(BlockPos pos, Operation<Double> original) {
        return getLastEntryCount() == 0 ? 0.0 : original.call(pos);
    }
}
