package org.polyfrost.polydium.mixin.client.perf.sodium;

import com.llamalad7.mixinextras.sugar.Local;
import net.caffeinemc.mods.sodium.client.model.quad.properties.ModelQuadFacing;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
//? if >= 1.21.11 {
import net.minecraft.world.level.block.VegetationBlock;
//?} else
//import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.polyfrost.polydium.client.perf.FarPlants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap = false)
public abstract class MixinFarPlantsBlocks {
    @Shadow private ChunkBuildBuffers buffers;

    @Unique private int polydium$plantStart = -1;

    @Inject(method = "renderModel", at = @At("HEAD"))
    private void polydium$startPlant(CallbackInfo ci, @Local(argsOnly = true) BlockState state) {
        //? if >= 1.21.11 {
        boolean plant = state.getBlock() instanceof VegetationBlock;
        //?} else
        //boolean plant = state.getBlock() instanceof BushBlock;

        this.polydium$plantStart = plant && FarPlants.enabled() ? this.polydium$diagonalCutoutVertices() : -1;
    }

    @Inject(method = "renderModel", at = @At("RETURN"))
    private void polydium$endPlant(CallbackInfo ci) {
        if (this.polydium$plantStart >= 0)
            ((FarPlants.Buffers) this.buffers).polydium$getPlantQuads().add(this.polydium$plantStart, this.polydium$diagonalCutoutVertices());
    }

    @Unique
    private int polydium$diagonalCutoutVertices() {
        return this.buffers.get(DefaultTerrainRenderPasses.CUTOUT).getVertexBuffer(ModelQuadFacing.UNASSIGNED).count();
    }
}
