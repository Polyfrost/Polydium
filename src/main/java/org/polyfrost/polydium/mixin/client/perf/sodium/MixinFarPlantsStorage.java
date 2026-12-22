package org.polyfrost.polydium.mixin.client.perf.sodium;

import com.llamalad7.mixinextras.sugar.Local;
import net.caffeinemc.mods.sodium.client.model.quad.properties.ModelQuadFacing;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion;
import org.polyfrost.polydium.client.perf.FarPlants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.data.SectionRenderDataStorage", remap = false)
public abstract class MixinFarPlantsStorage implements FarPlants.Storage {
    @Unique private int[] polydium$plantVertices;

    @Override
    public int polydium$getPlantVertices(int section) {
        return this.polydium$plantVertices == null ? 0 : this.polydium$plantVertices[section];
    }

    @Inject(method = "setVertexData", at = @At("HEAD"))
    private void polydium$storePlantVertices(CallbackInfo ci, @Local(argsOnly = true) int section, @Local(argsOnly = true) int[] segments) {
        int plants = segments.length > ModelQuadFacing.COUNT * 2 ? segments[segments.length - 1] : 0;

        if (this.polydium$plantVertices == null) {
            if (plants == 0)
                return;

            this.polydium$plantVertices = new int[RenderRegion.REGION_SIZE];
        }

        this.polydium$plantVertices[section] = plants;
    }
}
