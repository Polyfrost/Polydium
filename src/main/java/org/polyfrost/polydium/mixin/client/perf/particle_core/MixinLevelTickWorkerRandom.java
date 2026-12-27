package org.polyfrost.polydium.mixin.client.perf.particle_core;

//? if >= 1.21.10 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import org.polyfrost.polydium.client.perf.ParticleTickOverlap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Level.class)
public abstract class MixinLevelTickWorkerRandom {
    @ModifyReturnValue(method = "getRandom", at = @At("RETURN"))
    private RandomSource polydium$workerRandom(RandomSource random) {
        return ParticleTickOverlap.workerRandom(random);
    }
}
//?}
