package org.polyfrost.polydium.mixin.client.perf.smoothswapping;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.item.ItemStack;
import org.polyfrost.polydium.client.perf.SmoothSwappingSwaps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

import java.util.Map;

@Pseudo
@Mixin(targets = "dev.shwg.smoothswapping.SwapUtil", remap = false)
public abstract class MixinSmoothSwappingSlotIndex {
    // Every caller only looks the index up in the swap map, so with no swap running any index gives the same result
    @WrapMethod(method = "getSlotIndex", remap = false, require = 0, expect = 0)
    private static int polydium$skipIdleScan(ItemStack stack, Operation<Integer> original) {
        Map<?, ?> swaps = SmoothSwappingSwaps.swaps;
        return swaps != null && swaps.isEmpty() ? -1 : original.call(stack);
    }
}
