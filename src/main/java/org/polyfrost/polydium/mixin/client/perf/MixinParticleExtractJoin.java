package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
//? if >= 26.1 {
import net.minecraft.client.renderer.state.level.ParticlesRenderState;
//?} else
/*import net.minecraft.client.renderer.state.ParticlesRenderState;*/
import org.polyfrost.polydium.client.perf.ParticleExtractJoins;
import org.polyfrost.polydium.client.perf.ParticleParallelExtract;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Joins a particle extraction left running (Overlapped Particle Extraction) before the particles' render state is read
 * or cleared. Overlap only starts once the submit hook has run, so if these hooks are missing extraction stays joined.
 */
@Mixin(ParticlesRenderState.class)
public abstract class MixinParticleExtractJoin {
    // After the deferred extraction Particle Core's overlap runs at the same point (default order), which may start a job.
    @Inject(method = "submit", at = @At("HEAD"), order = 1100)
    private void polydium$joinExtractBeforeSubmit(CallbackInfo ci) {
        ParticleParallelExtract.joining(ParticleExtractJoins.Join.SUBMIT);
    }

    @Inject(method = "reset", at = @At("HEAD"))
    private void polydium$joinExtractBeforeReset(CallbackInfo ci) {
        ParticleParallelExtract.finishPending();
    }
}
//?}
