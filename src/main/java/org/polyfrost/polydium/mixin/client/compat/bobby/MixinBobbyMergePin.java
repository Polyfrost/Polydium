package org.polyfrost.polydium.mixin.client.compat.bobby;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.objectweb.asm.Opcodes;
import org.polyfrost.polydium.compat.BobbyMergeTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Mixin(targets = "de.johni0702.minecraft.bobby.Worlds", remap = false)
public abstract class MixinBobbyMergePin {
    @Unique
    private static final String polydium$MERGING_INTO = "Lde/johni0702/minecraft/bobby/Worlds$World;mergingIntoWorld:I";

    @WrapOperation(method = "processMerge", at = @At(value = "FIELD", target = polydium$MERGING_INTO, opcode = Opcodes.GETFIELD, ordinal = 0), require = 0)
    private int polydium$pinTarget(@Coerce Object sourceWorld, Operation<Integer> original) {
        BobbyMergeTarget world = (BobbyMergeTarget) sourceWorld;
        int target = world.polydium$getMergeTarget();
        if (target == BobbyMergeTarget.NONE) {
            target = original.call(sourceWorld);
            world.polydium$setMergeTarget(target);
        }
        return target;
    }

    @WrapOperation(method = "processMerge", at = @At(value = "FIELD", target = polydium$MERGING_INTO, opcode = Opcodes.GETFIELD, ordinal = 1), require = 0)
    private int polydium$waitForPinnedMerges(@Coerce Object otherWorld, Operation<Integer> original) {
        int target = ((BobbyMergeTarget) otherWorld).polydium$getMergeTarget();
        return target != BobbyMergeTarget.NONE ? target : original.call(otherWorld);
    }
}
