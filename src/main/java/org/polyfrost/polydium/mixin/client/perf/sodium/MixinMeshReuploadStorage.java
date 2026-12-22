package org.polyfrost.polydium.mixin.client.perf.sodium;

import com.llamalad7.mixinextras.sugar.Local;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion;
import org.polyfrost.polydium.client.perf.MeshHashes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.data.SectionRenderDataStorage", remap = false)
public abstract class MixinMeshReuploadStorage implements MeshHashes.Storage {
    @Unique
    private final long[] polydium$meshHashes = new long[RenderRegion.REGION_SIZE];

    @Override
    public long polydium$getMeshHash(int section) {
        return this.polydium$meshHashes[section];
    }

    @Override
    public void polydium$setMeshHash(int section, long hash) {
        this.polydium$meshHashes[section] = hash;
    }

    @Inject(method = "setVertexData", at = @At("HEAD"))
    private void polydium$forgetReplacedMesh(CallbackInfo ci, @Local(argsOnly = true) int section) {
        this.polydium$meshHashes[section] = MeshHashes.UNKNOWN;
    }

    @Inject(method = "removeData(IZZ)V", at = @At("HEAD"))
    private void polydium$forgetRemovedMesh(int section, boolean removeVertexData, boolean removeIndexData, CallbackInfo ci) {
        if (removeVertexData)
            this.polydium$meshHashes[section] = MeshHashes.EMPTY;
    }
}
