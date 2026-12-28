package org.polyfrost.polydium.mixin.client.perf.particle_core;

import net.minecraft.client.particle.ParticleEngine;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.ParticleLightCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ParticleEngine.class, priority = 1100)
public abstract class MixinParticleCoreLightCacheTable {
    // Runs after Particle Core's own hook here, which replaces the cache every tick
    @Inject(method = "tick", at = @At("HEAD"), order = 1100)
    private void polydium$allocateLightCache(CallbackInfo ci) {
        if (PolydiumToggles.particleLightCacheRead)
            ParticleLightCache.prepare(this);
    }
}
