package org.polyfrost.polydium.mixin.client.compat.fastnoise;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Arrays;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = {"org.codeberg.zenxarch.fastnoise.biome.FastBiomeGen", "org.codeberg.zenxarch.fastnoise.noise.FastBiomeGen"}, remap = false)
public abstract class MixinFastNoiseOldChunkBiomes {
    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/ChunkAccess;getSections()[Lnet/minecraft/world/level/chunk/LevelChunkSection;", remap = true), remap = false, require = 0)
    private static LevelChunkSection[] polydium$keepOldBiomes(LevelChunkSection[] sections, @Local(argsOnly = true) ChunkAccess chunk) {
        return chunk.isUpgrading() ? Arrays.copyOf(sections, chunk.getHeightAccessorForGeneration().getSectionsCount()) : sections;
    }
}
//?}
