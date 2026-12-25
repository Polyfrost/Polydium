package org.polyfrost.polydium.mixin.client.perf;

//? if < 1.21.4 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import org.polyfrost.polydium.client.perf.PrecipitationCaches;
import org.polyfrost.polydium.client.perf.PrecipitationCacheAccess;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(BiomeManager.class)
public class MixinPrecipitationCacheBiomeManager {
    @Shadow
    @Final
    private BiomeManager.NoiseBiomeSource noiseBiomeSource;

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @WrapMethod(method = "getBiome")
    private Holder<Biome> polydium$cachedBiome(BlockPos pos, Operation<Holder<Biome>> original) {
        ClientLevel level = PrecipitationCaches.activeLevel();
        if (level == null || this.noiseBiomeSource != level || !RenderSystem.isOnRenderThread()) {
            return original.call(pos);
        }
        return ((PrecipitationCacheAccess) level).polydium$precipitationCache().biome(level, pos, args -> original.call(pos));
    }
}
*///?}
