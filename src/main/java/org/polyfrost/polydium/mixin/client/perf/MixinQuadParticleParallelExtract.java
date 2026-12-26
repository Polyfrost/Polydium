package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

//? if >= 1.21.10 {
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.QuadParticleGroup;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.culling.Frustum;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
//?} else {
/*import net.minecraft.client.renderer.state.ParticleGroupRenderState;
import net.minecraft.client.renderer.state.QuadParticleRenderState;
*///?}
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.ParticleParallelExtract;
import org.polyfrost.polydium.client.perf.ParticleTickOverlap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Arrays;
import java.util.Queue;
import java.util.concurrent.ForkJoinPool;

/**
 * Extracts large particle groups on several threads. Each slice of the queue is extracted by a shadow group running the
 * original method, so every other mod's hooks on the loop still run; the shadows' render states are then appended to
 * this group's in slice order, which keeps vanilla's draw order.
 */
@Mixin(QuadParticleGroup.class)
public abstract class MixinQuadParticleParallelExtract {
    @Shadow
    @Final
    private ParticleRenderType particleType;
    // Package-private before 26.2.
    //? if >= 26.2 {
    @Shadow
    @Final
    private QuadParticleRenderState particleTypeRenderState;
    //?} else {
    /*@Shadow
    @Final
    QuadParticleRenderState particleTypeRenderState;
    *///?}

    @Unique
    private boolean polydium$isShadow;
    @Unique
    private QuadParticleGroup @Nullable [] polydium$shadows;
    @Unique
    private QuadParticleRenderState @Nullable [] polydium$states;
    @Unique
    private @Nullable Object @Nullable [] polydium$snapshot;

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void polydium$extractParallel(Frustum frustum, Camera camera, float partialTick, CallbackInfoReturnable<ParticleGroupRenderState> cir) {
        // A job left running is finished before any other extraction, parallel or not, so render states fill in extraction
        // order and shadows can be reused. Not on shadows: workers run those.
        boolean renderThread = RenderSystem.isOnRenderThread();
        if (!this.polydium$isShadow && renderThread) {
            ParticleParallelExtract.finishPending();
        }
        Queue<SingleQuadParticle> particles = ((QuadParticleGroup) (Object) this).particles;
        int tasks = ParticleParallelExtract.tasks(particles.size());
        if (this.polydium$isShadow || tasks < 2 || !PolydiumToggles.particleParallelExtract || !renderThread
                || !((Object) this instanceof ParticleTickOverlap.VanillaOnly flagged ? flagged.polydium$vanillaOnly() : ParticleParallelExtract.vanillaOnly(particles))) {
            return;
        }

        // Small chunks claimed from a shared counter: the render thread keeps extracting while workers wake up, and only
        // waits for chunks a worker has already started, never for a worker that hasn't.
        int size = particles.size();
        int chunks = ParticleParallelExtract.chunks(size);
        QuadParticleGroup[] shadows = this.polydium$shadows(chunks);
        int perChunk = (size + chunks - 1) / chunks;
        Object[] had = this.polydium$snapshot;
        Object[] snapshot = particles.toArray(had != null && had.length >= size ? had : new Object[size + (size >> 1)]);
        this.polydium$snapshot = snapshot;
        for (int t = 0; t < chunks; t++) {
            int from = Math.min(size, t * perChunk);
            ((ParticleParallelExtract.Slice<SingleQuadParticle>) shadows[t].particles).set(snapshot, from, Math.min(size, from + perChunk));
        }

        ParticleParallelExtract.Job job = new ParticleParallelExtract.Job(shadows, this.polydium$states(shadows), chunks, this.particleTypeRenderState,
                frustum, camera, partialTick, snapshot, size);
        ForkJoinPool pool = ParticleParallelExtract.pool();
        // Only the game's own group class: a subclass may read or change its state between extraction and submit.
        if ((Object) this.getClass() == QuadParticleGroup.class && ParticleParallelExtract.mayOverlap()) {
            // The workers take every chunk while the render thread goes on with the frame; it joins them before the
            // particles are submitted (or earlier, see ParticleParallelExtract.dispatching), helping with whatever is
            // still unclaimed then. The state is filled in at that point.
            job.launch(pool, Math.min(tasks, ParticleParallelExtract.WORKERS));
            ParticleParallelExtract.leavePending(job);
            cir.setReturnValue(this.particleTypeRenderState);
            return;
        }
        job.launch(pool, tasks - 1);
        job.finish();
        cir.setReturnValue(this.particleTypeRenderState);
    }

    @Unique
    private QuadParticleGroup[] polydium$shadows(int count) {
        QuadParticleGroup[] shadows = this.polydium$shadows;
        if (shadows == null || shadows.length < count) {
            int had = shadows == null ? 0 : shadows.length;
            shadows = shadows == null ? new QuadParticleGroup[count] : Arrays.copyOf(shadows, count);
            for (int t = had; t < count; t++) {
                QuadParticleGroup shadow = new QuadParticleGroup(((QuadParticleGroup) (Object) this).engine, this.particleType);
                ((MixinQuadParticleParallelExtract) (Object) shadow).polydium$isShadow = true;
                shadow.particles = new ParticleParallelExtract.Slice<>();
                shadows[t] = shadow;
            }
            this.polydium$shadows = shadows;
        }
        return shadows;
    }

    @Unique
    private QuadParticleRenderState[] polydium$states(QuadParticleGroup[] shadows) {
        QuadParticleRenderState[] states = this.polydium$states;
        if (states == null || states.length < shadows.length) {
            states = new QuadParticleRenderState[shadows.length];
            for (int t = 0; t < shadows.length; t++) {
                states[t] = this.polydium$state(shadows[t]);
            }
            this.polydium$states = states;
        }
        return states;
    }

    @Unique
    private QuadParticleRenderState polydium$state(QuadParticleGroup group) {
        return ((MixinQuadParticleParallelExtract) (Object) group).particleTypeRenderState;
    }
}
//?}
