package org.polyfrost.polydium.mixin.client.compat.bobby;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.longs.Long2LongMap;
import org.polyfrost.polydium.compat.BobbyMergeCopy;
import org.polyfrost.polydium.compat.BobbyMergeTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Mixin(targets = "de.johni0702.minecraft.bobby.Worlds", remap = false)
public abstract class MixinBobbyMergeStart {
    @WrapOperation(method = "updateWithLock", at = @At(value = "INVOKE", target = "Lde/johni0702/minecraft/bobby/Worlds;processMerge"))
    private boolean polydium$waitForQueuedSaves(@Coerce Object worlds, @Coerce Object sourceWorld, Operation<Boolean> original) {
        return ((BobbyMergeTarget) sourceWorld).polydium$areQueuedSavesDone() && original.call(worlds, sourceWorld);
    }

    @ModifyExpressionValue(method = "processMerge", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/longs/Long2LongMap;get(J)J", ordinal = 0))
    private long polydium$copyUnlessSaved(long targetAge, @Local Long2LongMap.Entry sourceChunk) {
        return BobbyMergeCopy.markUnlessOlder(targetAge, sourceChunk.getLongValue());
    }
}
