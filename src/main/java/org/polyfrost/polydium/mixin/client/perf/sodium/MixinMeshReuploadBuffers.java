package org.polyfrost.polydium.mixin.client.perf.sodium;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.caffeinemc.mods.sodium.client.render.chunk.data.BuiltSectionMeshParts;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import org.polyfrost.polydium.client.perf.MeshHashes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers", remap = false)
public abstract class MixinMeshReuploadBuffers {
    @ModifyReturnValue(method = "createMesh", at = @At("RETURN"))
    private BuiltSectionMeshParts polydium$hashMesh(BuiltSectionMeshParts mesh, @Local(argsOnly = true) TerrainRenderPass pass) {
        if (mesh != null && !pass.isTranslucent())
            ((MeshHashes.Mesh) mesh).polydium$setMeshHash(MeshHashes.of(mesh.getVertexData().getDirectBuffer(), mesh.getVertexSegments()));

        return mesh;
    }
}
