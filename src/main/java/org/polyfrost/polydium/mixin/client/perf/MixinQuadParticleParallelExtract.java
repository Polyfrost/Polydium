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
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.Arrays;
import java.util.Queue;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinTask;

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

    @WrapMethod(method = "extractRenderState")
    private ParticleGroupRenderState polydium$extractParallel(Frustum frustum, Camera camera, float partialTick, Operation<ParticleGroupRenderState> original) {
        Queue<Object> particles = ((ParticleGroupAccessor) this).polydium$particles();
        int tasks = ParticleParallelExtract.tasks(particles.size());
        if (this.polydium$isShadow || tasks < 2 || !PolydiumToggles.particleParallelExtract || !RenderSystem.isOnRenderThread()
                || !ParticleParallelExtract.vanillaOnly(particles) || PolydiumMixinPlugin.particleExtractHooked()) {
            return original.call(frustum, camera, partialTick);
        }

        QuadParticleGroup[] shadows = this.polydium$shadows(tasks);
        int perTask = (particles.size() + tasks - 1) / tasks, i = 0;
        for (Object particle : particles) {
            ((ParticleGroupAccessor) shadows[i++ / perTask]).polydium$particles().add(particle);
        }

        ForkJoinPool pool = ParticleParallelExtract.pool();
        ForkJoinTask<?>[] running = new ForkJoinTask<?>[tasks - 1];
        for (int t = 1; t < tasks; t++) {
            QuadParticleGroup shadow = shadows[t];
            running[t - 1] = pool.submit(() -> shadow.extractRenderState(frustum, camera, partialTick));
        }
        Throwable failure = null;
        try {
            shadows[0].extractRenderState(frustum, camera, partialTick);
        } catch (Throwable t) {
            failure = t;
        }
        for (ForkJoinTask<?> task : running) {
            try {
                task.join();
            } catch (Throwable t) {
                if (failure == null) failure = t;
            }
        }

        for (int t = 0; t < tasks; t++) {
            ((ParticleGroupAccessor) shadows[t]).polydium$particles().clear();
            if (failure == null) {
                ParticleParallelExtract.append(this.polydium$state(shadows[t]), this.particleTypeRenderState);
            }
        }
        if (failure instanceof RuntimeException e) throw e;
        if (failure instanceof Error e) throw e;
        if (failure != null) throw new RuntimeException(failure);
        return this.particleTypeRenderState;
    }

    @Unique
    private QuadParticleGroup[] polydium$shadows(int count) {
        QuadParticleGroup[] shadows = this.polydium$shadows;
        if (shadows == null || shadows.length < count) {
            int had = shadows == null ? 0 : shadows.length;
            shadows = shadows == null ? new QuadParticleGroup[count] : Arrays.copyOf(shadows, count);
            for (int t = had; t < count; t++) {
                QuadParticleGroup shadow = new QuadParticleGroup(((ParticleGroupAccessor) this).polydium$engine(), this.particleType);
                ((MixinQuadParticleParallelExtract) (Object) shadow).polydium$isShadow = true;
                shadows[t] = shadow;
            }
            this.polydium$shadows = shadows;
        }
        for (int t = 0; t < count; t++) {
            this.polydium$state(shadows[t]).clear();
        }
        return shadows;
    }

    @Unique
    private QuadParticleRenderState polydium$state(QuadParticleGroup group) {
        return ((MixinQuadParticleParallelExtract) (Object) group).particleTypeRenderState;
    }
}
//?}
