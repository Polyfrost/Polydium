package org.polyfrost.polydium.mixin.client.perf.sodium;

import org.jspecify.annotations.Nullable;

//? if >= 26.1 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.caffeinemc.mods.sodium.client.util.collections.BitArray;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.occlusion.DirectionalVisGraph", remap = false)
public abstract class MixinVisGraphScratch {
    @Unique
    private @Nullable BitArray polydium$visited;

    @WrapOperation(method = "resolveWithDirections", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/util/collections/BitArray;copy()Lnet/caffeinemc/mods/sodium/client/util/collections/BitArray;"))
    private BitArray polydium$inline$copyIntoScratch(BitArray blocks, Operation<BitArray> original) {
        BitArray visited = this.polydium$visited;
        if (visited == null) {
            this.polydium$visited = original.call(blocks);
            return this.polydium$visited;
        }
        long[] from = ((BitArrayAccessor) blocks).polydium$words();
        System.arraycopy(from, 0, ((BitArrayAccessor) visited).polydium$words(), 0, from.length);
        return visited;
    }
}
//?}
