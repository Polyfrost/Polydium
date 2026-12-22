package org.polyfrost.polydium.mixin.client.perf.smoothswapping;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.objectweb.asm.Opcodes;
import org.polyfrost.polydium.client.perf.SmoothSwappingSwaps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

@Pseudo
@Mixin(targets = "dev.shwg.smoothswapping.SmoothSwapping", remap = false)
public abstract class MixinSmoothSwappingSwaps {
    @WrapOperation(method = "init", at = @At(value = "FIELD", target = "Ldev/shwg/smoothswapping/SmoothSwapping;swaps:Ljava/util/Map;", opcode = Opcodes.PUTSTATIC, remap = false), remap = false, require = 0, expect = 0)
    private static void polydium$shareSwaps(Map<?, ?> swaps, Operation<Void> original) {
        SmoothSwappingSwaps.swaps = swaps;
        original.call(swaps);
    }
}
