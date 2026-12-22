package org.polyfrost.polydium.mixin.client.perf.particlerain;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

// The mod looks up the biome of the same position again for every active particle type
@Pseudo
@Mixin(targets = "pigcart.particlerain.ParticleSpawner", remap = false)
public abstract class MixinParticleRainBiomeOnce {
    @Unique
    private static final String POLYDIUM$GET_BIOME = /*? if >= 26.1 {*/"Lnet/minecraft/client/multiplayer/ClientLevel;getBiome(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/core/Holder;"/*?} else {*//*"Lnet/minecraft/class_638;method_23753(Lnet/minecraft/class_2338;)Lnet/minecraft/class_6880;"*//*?}*/;

    @WrapOperation(method = "tickBlockFX", at = @At(value = "INVOKE", target = POLYDIUM$GET_BIOME, remap = false), remap = false, require = 0, expect = 0)
    private static Holder<Biome> polydium$biomeOnce(ClientLevel level, BlockPos pos, Operation<Holder<Biome>> original, @Share("biome") LocalRef<Holder<Biome>> biomeRef) {
        Holder<Biome> biome = biomeRef.get();
        if (biome == null) {
            biome = original.call(level, pos);
            biomeRef.set(biome);
        }
        return biome;
    }
}
