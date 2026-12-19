package org.polyfrost.polydium.mixin.client.perf.bettergrassify;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
//? if >= 26.1 {
import net.minecraft.client.renderer.block.BlockAndTintGetter;
//?} else
/*import net.minecraft.world.level.BlockAndTintGetter;*/
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "dev.ultimatchamp.bettergrass.util.BetterSnowUtils", remap = false)
public abstract class MixinBetterSnowNeighbourScan {
    //? if >= 26.1 {
    @ModifyExpressionValue(method = "getLayerNeighbour(Lnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;", at = @At(value = "FIELD", target = "Ldev/ultimatchamp/bettergrass/util/BetterGrassifyCacheUtils;BETTER_SNOW_CACHE:Ljava/util/List;"), require = 0)
    //?} else
    /*@ModifyExpressionValue(method = "getLayerNeighbour(Lnet/minecraft/class_1920;Lnet/minecraft/class_2338;)Lnet/minecraft/class_2680;", at = @At(value = "FIELD", target = "Ldev/ultimatchamp/bettergrass/util/BetterGrassifyCacheUtils;BETTER_SNOW_CACHE:Ljava/util/List;"), require = 0)*/
    private static List<Block> polydium$skipWithoutLayerBeside(List<Block> layers, @Local(argsOnly = true) BlockAndTintGetter level, @Local(argsOnly = true) BlockPos pos) {
        BlockPos.MutableBlockPos neighbour = new BlockPos.MutableBlockPos();
        BlockState previous = null;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockState state = level.getBlockState(neighbour.setWithOffset(pos, direction));
            if (state == previous)
                continue;
            if (polydium$isLayer(layers, state.getBlock()))
                return layers;
            previous = state;
        }
        return List.of();
    }

    @Unique
    private static boolean polydium$isLayer(List<Block> layers, Block block) {
        boolean countsAsSnow = block == Blocks.SNOW_BLOCK || block == Blocks.POWDER_SNOW;
        for (Block layer : layers) {
            if (block == layer || countsAsSnow && layer == Blocks.SNOW)
                return true;
        }
        return false;
    }
}
