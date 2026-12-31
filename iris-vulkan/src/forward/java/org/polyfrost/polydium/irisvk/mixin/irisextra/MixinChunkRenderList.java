package org.polyfrost.polydium.irisvk.mixin.irisextra;

import net.caffeinemc.mods.sodium.client.render.chunk.lists.ChunkRenderList;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion;
import org.polyfrost.polydium.iris.shadows.ShadowRenderingState;
import org.polyfrost.polydium.irisvk.irisextra.ShadowFaceCulling;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChunkRenderList.class, remap = false)
public class MixinChunkRenderList {
    @Shadow
    @Final
    private RenderRegion region;

    @Unique
    private int polydium$shadowBatchKey;

    @Inject(method = "prepareForRender", at = @At("HEAD"))
    private void polydium$rebuildForNewLight(CallbackInfo ci) {
        if (!ShadowRenderingState.areShadowsCurrentlyBeingRendered()) return;
        int key = ShadowFaceCulling.batchKey();
        if (key != this.polydium$shadowBatchKey) {
            this.polydium$shadowBatchKey = key;
            this.region.clearAllCachedBatches();
        }
    }
}
