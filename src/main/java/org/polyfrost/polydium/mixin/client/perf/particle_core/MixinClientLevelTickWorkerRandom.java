package org.polyfrost.polydium.mixin.client.perf.particle_core;

//? if >= 1.21.10 {
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import org.polyfrost.polydium.client.perf.ParticleTickOverlap;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ClientLevel.class)
public abstract class MixinClientLevelTickWorkerRandom extends Level {
    @SuppressWarnings("NullAway") // never runs, mixin constructors are dropped
    private MixinClientLevelTickWorkerRandom() {
        //? if >= 26.4 {
        super(null, null, null, null, false, 0);
        //?} else
        /*super(null, null, null, null, false, false, 0L, 0);*/
    }

    @Override
    @SuppressWarnings("MixinOverride")
    public RandomSource getRandom() {
        return ParticleTickOverlap.workerRandom(super.getRandom());
    }
}
//?}
