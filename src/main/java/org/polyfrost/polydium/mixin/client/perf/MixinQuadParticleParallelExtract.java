package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.10 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.QuadParticleGroup;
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

import java.util.ArrayDeque;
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
    private QuadParticleGroup[] polydium$shadows;
    @Unique
    private QuadParticleRenderState[] polydium$states;
    @Unique
    private Object[] polydium$snapshot;

    @WrapMethod(method = "extractRenderState")
    private ParticleGroupRenderState polydium$extractParallel(Frustum frustum, Camera camera, float partialTick, Operation<ParticleGroupRenderState> original) {
        // A job left running (Overlapped Particle Extraction) is finished before any other extraction, parallel or not,
        // so render states fill in extraction order and shadows can be reused. Not on shadows: workers run those.
        boolean renderThread = RenderSystem.isOnRenderThread();
        if (!this.polydium$isShadow && renderThread) {
            ParticleParallelExtract.finishPending();
        }
        Queue<Object> particles = ((ParticleGroupAccessor) this).polydium$particles();
        int tasks = ParticleParallelExtract.tasks(particles.size());
        if (this.polydium$isShadow || tasks < 2 || !PolydiumToggles.particleParallelExtract || !renderThread
                || !((Object) this instanceof ParticleTickOverlap.VanillaOnly flagged ? flagged.polydium$vanillaOnly() : ParticleParallelExtract.vanillaOnly(particles))) {
            return original.call(frustum, camera, partialTick);
        }

        // Small chunks claimed from a shared counter: the render thread keeps extracting while workers wake up, and only
        // waits for chunks a worker has already started, never for a worker that hasn't.
        int size = particles.size();
        int chunks = ParticleParallelExtract.chunks(size);
        boolean slices = ParticleParallelExtract.PORTED && PolydiumToggles.particleExtractSlices;
        QuadParticleGroup[] shadows = this.polydium$shadows(chunks, slices);
        int perChunk = (size + chunks - 1) / chunks;
        Object[] snapshot = null;
        if (slices) {
            Object[] had = this.polydium$snapshot;
            snapshot = particles.toArray(had != null && had.length >= size ? had : new Object[size + (size >> 1)]);
            this.polydium$snapshot = snapshot;
            for (int t = 0; t < chunks; t++) {
                int from = Math.min(size, t * perChunk);
                ((ParticleParallelExtract.Slice) ((ParticleGroupAccessor) shadows[t]).polydium$particles()).set(snapshot, from, Math.min(size, from + perChunk));
            }
        } else {
            int i = 0;
            for (Object particle : particles) {
                ((ParticleGroupAccessor) shadows[i++ / perChunk]).polydium$particles().add(particle);
            }
        }

        ParticleParallelExtract.Job job = new ParticleParallelExtract.Job(shadows, this.polydium$states, chunks, this.particleTypeRenderState,
                frustum, camera, partialTick, snapshot, size);
        ForkJoinPool pool = ParticleParallelExtract.pool();
        // Only the game's own group class: a subclass may read or change its state between extraction and submit.
        if (ParticleParallelExtract.PORTED && PolydiumToggles.particleExtractOverlap && (Object) this.getClass() == QuadParticleGroup.class
                && ParticleParallelExtract.mayOverlap()) {
            // The workers take every chunk while the render thread goes on with the frame; it joins them before the
            // particles are submitted (or earlier, see ParticleParallelExtract.dispatching), helping with whatever is
            // still unclaimed then. The state is filled in at that point.
            job.launch(pool, Math.min(tasks, ParticleParallelExtract.WORKERS));
            ParticleParallelExtract.leavePending(job);
            return this.particleTypeRenderState;
        }
        job.launch(pool, tasks - 1);
        job.finish();
        return this.particleTypeRenderState;
    }

    @Unique
    private QuadParticleGroup[] polydium$shadows(int count, boolean slices) {
        QuadParticleGroup[] shadows = this.polydium$shadows;
        if (shadows == null || shadows.length < count) {
            int had = shadows == null ? 0 : shadows.length;
            shadows = shadows == null ? new QuadParticleGroup[count] : Arrays.copyOf(shadows, count);
            for (int t = had; t < count; t++) {
                QuadParticleGroup shadow = new QuadParticleGroup(((ParticleGroupAccessor) this).polydium$engine(), this.particleType);
                ((MixinQuadParticleParallelExtract) (Object) shadow).polydium$isShadow = true;
                ((ParticleGroupAccessor) shadow).polydium$setParticles(new ArrayDeque<>());
                shadows[t] = shadow;
            }
            this.polydium$shadows = shadows;
            QuadParticleRenderState[] states = new QuadParticleRenderState[shadows.length];
            for (int t = 0; t < shadows.length; t++) {
                states[t] = this.polydium$state(shadows[t]);
            }
            this.polydium$states = states;
        }
        for (int t = 0; t < count; t++) {
            this.polydium$state(shadows[t]).clear();
            // Empty already after every finished job; cleared again so a queue left full by a failure is never replayed.
            ((ParticleGroupAccessor) shadows[t]).polydium$particles().clear();
            // Shadows never tick or take new particles, so their queue can be swapped for a slice and back.
            ParticleGroupAccessor shadow = (ParticleGroupAccessor) shadows[t];
            if (slices != shadow.polydium$particles() instanceof ParticleParallelExtract.Slice) {
                shadow.polydium$setParticles(slices ? new ParticleParallelExtract.Slice() : new ArrayDeque<>());
            }
        }
        return shadows;
    }

    @Unique
    private QuadParticleRenderState polydium$state(QuadParticleGroup group) {
        return ((MixinQuadParticleParallelExtract) (Object) group).particleTypeRenderState;
    }
}
//?}
