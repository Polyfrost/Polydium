package org.polyfrost.polydium.mixin.client.perf.sodium;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.caffeinemc.mods.sodium.client.render.chunk.data.SectionRenderDataStorage;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.ChunkRenderList;
import org.polyfrost.polydium.client.perf.FarPlants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.DefaultChunkRenderer", remap = false)
public abstract class MixinFarPlantsDraw {
    @WrapOperation(method = "fillCommandBuffer", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/data/SectionRenderDataStorage;getDataPointer(I)J"))
    private static long polydium$inline$skipFarPlants(SectionRenderDataStorage storage, int section, Operation<Long> original, @Local(argsOnly = true) ChunkRenderList list) {
        long mesh = original.call(storage, section);
        int plants = FarPlants.enabled() ? ((FarPlants.Storage) storage).polydium$getPlantVertices(section) : 0;

        return plants > 0 && ((FarPlants.RenderList) list).polydium$isFarForPlants(section) ? FarPlants.withoutPlants(mesh, plants) : mesh;
    }
}
