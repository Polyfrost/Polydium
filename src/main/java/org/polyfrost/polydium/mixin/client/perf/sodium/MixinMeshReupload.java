package org.polyfrost.polydium.mixin.client.perf.sodium;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalLongRef;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildOutput;
import net.caffeinemc.mods.sodium.client.render.chunk.data.BuiltSectionMeshParts;
import net.caffeinemc.mods.sodium.client.render.chunk.data.SectionRenderDataStorage;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import org.polyfrost.polydium.client.perf.MeshHashes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegionManager", remap = false)
public abstract class MixinMeshReupload {
    @WrapOperation(method = "uploadResults*", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/data/SectionRenderDataStorage;removeVertexData(I)V"))
    private void polydium$keepSameMesh(SectionRenderDataStorage storage, int section, Operation<Void> original, @Local ChunkBuildOutput output, @Local TerrainRenderPass pass, @Share("polydium$keep") LocalBooleanRef keep) {
        // New translucent index data relies on the vertex path having cleared the cached batch
        if (!pass.isTranslucent()) {
            BuiltSectionMeshParts mesh = output.getMesh(pass);
            long hash = mesh == null ? MeshHashes.EMPTY : ((MeshHashes.Mesh) mesh).polydium$getMeshHash();
            keep.set(MeshHashes.matches(((MeshHashes.Storage) storage).polydium$getMeshHash(section), hash));
        }

        if (!keep.get())
            original.call(storage, section);
    }

    @WrapOperation(method = "uploadResults*", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/region/RenderRegion;clearCachedBatchFor(Lnet/caffeinemc/mods/sodium/client/render/chunk/terrain/TerrainRenderPass;)V", ordinal = 0))
    private void polydium$keepBatch(RenderRegion region, TerrainRenderPass pass, Operation<Void> original, @Share("polydium$keep") LocalBooleanRef keep) {
        if (!keep.get())
            original.call(region, pass);
    }

    @WrapOperation(method = "uploadResults*", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildOutput;getMesh(Lnet/caffeinemc/mods/sodium/client/render/chunk/terrain/TerrainRenderPass;)Lnet/caffeinemc/mods/sodium/client/render/chunk/data/BuiltSectionMeshParts;"))
    private BuiltSectionMeshParts polydium$skipSameMesh(ChunkBuildOutput output, TerrainRenderPass pass, Operation<BuiltSectionMeshParts> original, @Share("polydium$keep") LocalBooleanRef keep) {
        if (keep.get()) {
            keep.set(false);
            return null;
        }

        return original.call(output, pass);
    }

    @WrapOperation(method = "uploadResults*", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/data/BuiltSectionMeshParts;getVertexSegments()[I"))
    private int[] polydium$readHash(BuiltSectionMeshParts mesh, Operation<int[]> original, @Share("polydium$hash") LocalLongRef hash) {
        hash.set(((MeshHashes.Mesh) mesh).polydium$getMeshHash());
        return original.call(mesh);
    }

    @WrapOperation(method = "uploadResults*", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/data/SectionRenderDataStorage;setVertexData"))
    private void polydium$storeHash(SectionRenderDataStorage storage, int section, @Coerce Object segment, int[] vertexSegments, Operation<Void> original, @Share("polydium$hash") LocalLongRef hash) {
        original.call(storage, section, segment, vertexSegments);
        ((MeshHashes.Storage) storage).polydium$setMeshHash(section, hash.get());
    }
}
