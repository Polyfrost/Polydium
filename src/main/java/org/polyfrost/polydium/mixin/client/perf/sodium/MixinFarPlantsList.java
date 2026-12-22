package org.polyfrost.polydium.mixin.client.perf.sodium;

import com.llamalad7.mixinextras.sugar.Local;
import net.caffeinemc.mods.sodium.client.render.chunk.LocalSectionIndex;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
import net.minecraft.core.SectionPos;
import org.polyfrost.polydium.client.perf.FarPlants;
import org.polyfrost.polydium.client.perf.PlantBorder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.lists.ChunkRenderList", remap = false)
public abstract class MixinFarPlantsList implements FarPlants.RenderList {
    @Shadow @Final private RenderRegion region;

    @Unique private final PlantBorder polydium$plantBorder = new PlantBorder();

    @Override
    public boolean polydium$isFarForPlants(int section) {
        return this.polydium$plantBorder.isFar(LocalSectionIndex.unpackX(section), LocalSectionIndex.unpackY(section), LocalSectionIndex.unpackZ(section));
    }

    @Inject(method = "prepareForRender", at = @At("TAIL"))
    private void polydium$movePlantBorder(CallbackInfo ci, @Local(argsOnly = true) SectionPos camera) {
        boolean changed = FarPlants.enabled()
                ? this.polydium$plantBorder.move(camera.getX() - this.region.getChunkX(), camera.getY() - this.region.getChunkY(), camera.getZ() - this.region.getChunkZ())
                : this.polydium$plantBorder.forget();

        if (changed)
            this.region.clearCachedBatchFor(DefaultTerrainRenderPasses.CUTOUT);
    }
}
