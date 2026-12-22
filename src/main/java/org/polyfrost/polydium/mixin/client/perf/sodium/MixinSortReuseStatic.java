package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if < 26.2 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import org.polyfrost.polydium.client.perf.PerfClock;
import org.polyfrost.polydium.client.perf.QuadSort;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.util.sorting.VertexSorters", remap = false)
public abstract class MixinSortReuseStatic {
    // Sodium before 0.8.12 sorts in sort() itself, later versions in the other two, and 0.6 and 0.7 have none of them
    @WrapOperation(
            method = {
                    "sort(Ljava/nio/ByteBuffer;IILnet/caffeinemc/mods/sodium/client/util/sorting/VertexSortingExtended;)[I",
                    "sortWithCentroid(Ljava/nio/ByteBuffer;IILnet/caffeinemc/mods/sodium/client/util/sorting/VertexSortingExtended;)[I",
                    "sortWithPerspective(Ljava/nio/ByteBuffer;IILnet/caffeinemc/mods/sodium/client/util/sorting/VertexSortingExtended;FFF)[I"
            },
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/caffeinemc/mods/sodium/client/util/sorting/RadixSort;sortIndirect([I[IZ)V"
            ),
            require = 0,
            expect = 0
    )
    private static void polydium$reuseOrder(int[] perm, int[] keys, boolean stable, Operation<Void> original) {
        if (!stable || !RenderSystem.isOnRenderThread()) {
            original.call(perm, keys, stable);
            return;
        }
        if (QuadSort.reuse(PerfClock.frame, perm, keys)) {
            return;
        }
        original.call(perm, keys, stable);
        QuadSort.remember(perm);
    }
}
*///?}
