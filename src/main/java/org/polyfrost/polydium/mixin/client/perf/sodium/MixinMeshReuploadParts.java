package org.polyfrost.polydium.mixin.client.perf.sodium;

import org.polyfrost.polydium.client.perf.MeshHashes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.data.BuiltSectionMeshParts", remap = false)
public abstract class MixinMeshReuploadParts implements MeshHashes.Mesh {
    @Unique
    private long polydium$meshHash = MeshHashes.UNKNOWN;

    @Override
    public long polydium$getMeshHash() {
        return this.polydium$meshHash;
    }

    @Override
    public void polydium$setMeshHash(long hash) {
        this.polydium$meshHash = hash;
    }
}
