package org.polyfrost.polydium.mixin.client.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.biome.Climate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.polyfrost.lint.annotations.AllowInjector;

@Mixin(targets = "net.minecraft.world.level.biome.Climate$RTree")
public abstract class MixinClimateSearchScratch {
    @Unique
    private static final ThreadLocal<long[]> polydium$target = ThreadLocal.withInitial(() -> new long[7]);

    // Skips original on purpose: toParameterArray is pure and its allocation is what this avoids
    @AllowInjector.OriginalCall(reason = "Fills a reused scratch array; the call it replaces allocates a new one each time")
    @WrapOperation(method = "search", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/Climate$TargetPoint;toParameterArray()[J"))
    private long[] polydium$scratchTarget(Climate.TargetPoint target, Operation<long[]> original) {
        long[] array = polydium$target.get();
        array[0] = target.temperature();
        array[1] = target.humidity();
        array[2] = target.continentalness();
        array[3] = target.erosion();
        array[4] = target.depth();
        array[5] = target.weirdness();
        return array;
    }
}
