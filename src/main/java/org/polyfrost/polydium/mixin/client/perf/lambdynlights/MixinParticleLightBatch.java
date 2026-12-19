package org.polyfrost.polydium.mixin.client.perf.lambdynlights;

import net.minecraft.client.particle.Particle;
import org.polyfrost.polydium.client.perf.ParticleLightBatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

@Pseudo
@Mixin(targets = "dev.lambdaurora.lambdynlights.engine.source.ParticleLightSourceBehavior", remap = false)
public abstract class MixinParticleLightBatch {
    @WrapMethod(method = "tickParticle", remap = false, require = 0)
    private static void polydium$inline$batchOffThread(Particle particle, Operation<Void> original) {
        if (!ParticleLightBatch.defer(particle))
            original.call(particle);
    }
}
