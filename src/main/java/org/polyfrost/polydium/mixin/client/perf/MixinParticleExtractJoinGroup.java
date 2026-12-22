package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import com.mojang.blaze3d.systems.RenderSystem;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
//?} else
/*import net.minecraft.client.renderer.state.QuadParticleRenderState;*/
import org.polyfrost.polydium.client.perf.ParticleParallelExtract;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Joins a particle extraction left running (Overlapped Particle Extraction) before any one group's state is submitted.
 * ParticlesRenderState.submit already joins it (MixinParticleExtractJoin), but a renderer can submit the groups itself:
 * Iris's mixed particle pass goes through ParticlesRenderState.particles directly. The job is taken off pending before it
 * finishes, so its states are appended once, by whichever join comes first.
 */
@Mixin(QuadParticleRenderState.class)
public abstract class MixinParticleExtractJoinGroup {
    @Inject(method = "submit", at = @At("HEAD"))
    private void polydium$joinExtractBeforeGroupSubmit(CallbackInfo ci) {
        if (RenderSystem.isOnRenderThread())
            ParticleParallelExtract.finishPending();
    }
}
//?}
