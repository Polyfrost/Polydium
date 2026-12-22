package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 26.1 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
import org.polyfrost.polydium.client.perf.IrisShaders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion", remap = false)
public abstract class MixinArenaDefragBatches {
    @WrapOperation(
            method = "onGeometrySegmentChange",
            at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/region/RenderRegion;clearAllCachedBatches()V"),
            require = 0, expect = 0
    )
    private void polydium$clearMovedPass(RenderRegion region, Operation<Void> original, @Local(argsOnly = true) int ownerIndex) {
        // Iris keeps separate shadow batches, which only its own full clear reaches
        if (IrisShaders.packInUse())
            original.call(region);
        else
            region.clearCachedBatchFor(DefaultTerrainRenderPasses.ALL[RenderRegion.unpackPassIndex(ownerIndex)]);
    }
}
//?}
