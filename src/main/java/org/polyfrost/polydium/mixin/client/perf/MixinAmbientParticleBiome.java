package org.polyfrost.polydium.mixin.client.perf;

//? if < 1.21.11 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientLevel.class)
public abstract class MixinAmbientParticleBiome {
    @AllowInjector.OriginalCall(reason = "Reads the stored biome without blending the borders between biomes, like 1.21.11")
    @WrapOperation(method = "doAnimateTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getBiome(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/Holder;"))
    private Holder<Biome> polydium$storedBiome(ClientLevel level, BlockPos pos, Operation<Holder<Biome>> original) {
        return level.getBiomeManager().getNoiseBiomeAtPosition(pos);
    }
}
*///?}
