package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 1.21.8 || < 1.21.4 {
import java.util.Arrays;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
//? if >= 1.21.10 {
import com.mojang.blaze3d.vertex.CompactVectorArray;
//?} else {
/*import org.joml.Vector3f;
*///?}
import net.caffeinemc.mods.sodium.client.util.MathUtil;
import net.caffeinemc.mods.sodium.client.util.sorting.RadixSort;
import net.caffeinemc.mods.sodium.client.util.sorting.VertexSortingExtended;
import org.polyfrost.polydium.client.perf.PerfClock;
import org.polyfrost.polydium.client.perf.QuadSort;
import org.polyfrost.polydium.client.perf.SharedQuadSorter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.util.sorting.VertexSorters$AbstractSorter", remap = false)
public abstract class MixinSortReuse implements SharedQuadSorter {
    @WrapOperation(
            method = /*? if >= 1.21.10 {*/"sort(Lcom/mojang/blaze3d/vertex/CompactVectorArray;)[I"/*?} else {*//*"sort([Lorg/joml/Vector3f;)[I"*//*?}*/,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/caffeinemc/mods/sodium/client/util/sorting/RadixSort;sortIndirect([I[IZ)V"
            )
    )
    private void polydium$reuseOrder(int[] perm, int[] keys, boolean stable, Operation<Void> original) {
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

    @Override
    public int[] polydium$sortShared(/*? if >= 1.21.10 {*/CompactVectorArray/*?} else {*//*Vector3f[]*//*?}*/ centroids) {
        VertexSortingExtended sorting = (VertexSortingExtended) (Object) this;
        int length = centroids./*? if >= 1.21.10 {*/size()/*?} else {*//*length*//*?}*/;
        int[] keys = QuadSort.keys(length);
        for (int index = 0; index < length; index++) {
            keys[index] = ~MathUtil.floatToComparableInt(sorting.applyMetric(/*? if >= 1.21.10 {*/centroids.getX(index), centroids.getY(index), centroids.getZ(index)/*?} else {*//*centroids[index]*//*?}*/));
        }
        int[] order = QuadSort.reuseShared(PerfClock.frame, keys, length);
        if (order != null) {
            return order;
        }
        int[] perm = new int[length];
        for (int index = 0; index < length; index++) {
            perm[index] = index;
        }
        RadixSort.sortIndirect(perm, Arrays.copyOf(keys, length), true);
        QuadSort.rememberOwned(perm);
        return perm;
    }
}
//?} else {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import org.joml.Vector3f;
import org.polyfrost.polydium.client.perf.LegacyQuadSort;
import org.polyfrost.polydium.client.perf.PerfClock;
import org.polyfrost.polydium.client.perf.QuadSort;
import org.polyfrost.polydium.client.perf.SharedQuadSorter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.util.sorting.VertexSorters$AbstractVertexSorter", remap = false)
public abstract class MixinSortReuse implements SharedQuadSorter {
    @Shadow
    protected abstract float getKey(Vector3f position);

    @WrapOperation(method = "mergeSort", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/util/sorting/MergeSort;mergeSort([F)[I"))
    private int[] polydium$reuseOrder(float[] distances, Operation<int[]> original) {
        if (!RenderSystem.isOnRenderThread()) {
            return original.call(distances);
        }
        int length = distances.length;
        int[] keys = QuadSort.keys(length);
        for (int index = 0; index < length; index++) {
            keys[index] = LegacyQuadSort.descendingKey(distances[index]);
        }
        int[] order = QuadSort.reuseShared(PerfClock.frame, keys, length);
        if (order != null) {
            return order.clone();
        }
        int[] perm = original.call(distances);
        QuadSort.remember(perm);
        return perm;
    }

    @Override
    public int[] polydium$sortShared(Vector3f[] centroids) {
        int length = centroids.length;
        int[] keys = QuadSort.keys(length);
        for (int index = 0; index < length; index++) {
            keys[index] = LegacyQuadSort.descendingKey(this.getKey(centroids[index]));
        }
        int[] order = QuadSort.reuseShared(PerfClock.frame, keys, length);
        if (order != null) {
            return order;
        }
        int[] perm = LegacyQuadSort.order(keys, length);
        QuadSort.rememberOwned(perm);
        return perm;
    }
}
*///?}
