package org.polyfrost.polydium.mixin.client.perf.sodium;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.caffeinemc.mods.sodium.client.model.quad.properties.ModelQuadFacing;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.builder.ChunkMeshBufferBuilder;
import org.lwjgl.system.MemoryUtil;
import org.polyfrost.polydium.client.perf.FarPlants;
import org.polyfrost.polydium.client.perf.PlantQuads;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.ByteBuffer;
import java.util.Arrays;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers", remap = false)
public abstract class MixinFarPlantsBuffers implements FarPlants.Buffers {
    @Unique private final PlantQuads polydium$plantQuads = new PlantQuads();

    @Override
    public PlantQuads polydium$getPlantQuads() {
        return this.polydium$plantQuads;
    }

    @Inject(method = "init", at = @At("HEAD"))
    private void polydium$forgetPlants(CallbackInfo ci) {
        this.polydium$plantQuads.clear();
    }

    // The plant count goes in an extra segment with no vertices, which Sodium skips and the mesh hash includes.
    @ModifyExpressionValue(method = "createMesh", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildBuffers;makeVertexSegments()[I"))
    private int[] polydium$plantsFirst(int[] segments, @Local(argsOnly = true) TerrainRenderPass pass, @Local(argsOnly = true, ordinal = 1) boolean sliceReordering) {
        if (pass != DefaultTerrainRenderPasses.CUTOUT || !sliceReordering || this.polydium$plantQuads.isEmpty())
            return segments;

        ChunkMeshBufferBuilder buffer = ((ChunkBuildBuffers) (Object) this).get(pass).getVertexBuffer(ModelQuadFacing.UNASSIGNED);
        ByteBuffer vertices = buffer.slice();

        this.polydium$plantQuads.moveToFront(MemoryUtil.memAddress(vertices), buffer.count(), vertices.remaining() / buffer.count());

        int[] extended = Arrays.copyOf(segments, segments.length + 2);
        extended[extended.length - 1] = this.polydium$plantQuads.vertices();
        return extended;
    }
}
