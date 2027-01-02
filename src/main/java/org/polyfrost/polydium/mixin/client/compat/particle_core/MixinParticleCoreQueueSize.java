package org.polyfrost.polydium.mixin.client.compat.particle_core;

//? if >= 26.2 {
import net.minecraft.client.particle.ParticleGroup;
//?} else if >= 1.21.10 {
/*import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleGroup;
*///?} else {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
*///?}
import org.polyfrost.polydium.compat.GrowingEvictingQueue;
import org.spongepowered.asm.mixin.Mixin;
//? if >= 1.21.10 && < 26.2 {
/*import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
*///?}
import org.spongepowered.asm.mixin.injection.At;
//? if >= 1.21.10 && < 26.2
/*import org.spongepowered.asm.mixin.injection.Inject;*/
import org.spongepowered.asm.mixin.injection.ModifyArg;
//? if >= 1.21.10 && < 26.2
/*import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;*/
//? if < 26.2
/*import java.util.Queue;*/

// Particle Core allocates as many slots as its max particles setting, which runs out of memory with a high one
//? if >= 26.2 {
@Mixin(ParticleGroup.class)
public abstract class MixinParticleCoreQueueSize {
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/util/ArrayDeque;<init>(I)V"))
    private int polydium$growOnDemand(int maxParticles) {
        return Math.min(maxParticles, GrowingEvictingQueue.INITIAL_CAPACITY);
    }
}
//?} else if >= 1.21.10 {
/*@Mixin(ParticleGroup.class)
public abstract class MixinParticleCoreQueueSize<P extends Particle> {
    @Shadow @Final @Mutable protected Queue<P> particles;

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/EvictingQueue;create(I)Lcom/google/common/collect/EvictingQueue;"))
    private int polydium$limitAllocation(int maxParticles, @Share("maxParticles") LocalIntRef maxParticlesRef) {
        maxParticlesRef.set(maxParticles);
        return Math.min(maxParticles, GrowingEvictingQueue.INITIAL_CAPACITY);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void polydium$growOnDemand(CallbackInfo ci, @Share("maxParticles") LocalIntRef maxParticlesRef) {
        int maxParticles = maxParticlesRef.get();
        if (maxParticles > GrowingEvictingQueue.INITIAL_CAPACITY) this.particles = new GrowingEvictingQueue<>(maxParticles);
    }
}
*///?} else {
/*// Particle Core creates the queue in a lambda of its own mixin, which is gone when its max particles feature is disabled
@Mixin(value = ParticleEngine.class, priority = 200000)
public abstract class MixinParticleCoreQueueSize {
    @ModifyArg(method = "/lambda\\$particle_core_particleCount\\$/", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/EvictingQueue;create(I)Lcom/google/common/collect/EvictingQueue;"), remap = false, require = 0, expect = 0)
    private static int polydium$limitAllocation(int maxParticles, @Share("maxParticles") LocalIntRef maxParticlesRef) {
        maxParticlesRef.set(maxParticles);
        return Math.min(maxParticles, GrowingEvictingQueue.INITIAL_CAPACITY);
    }

    @ModifyReturnValue(method = "/lambda\\$particle_core_particleCount\\$/", at = @At("RETURN"), remap = false, require = 0, expect = 0)
    private static Queue<Particle> polydium$growOnDemand(Queue<Particle> particles, @Share("maxParticles") LocalIntRef maxParticlesRef) {
        int maxParticles = maxParticlesRef.get();
        return maxParticles > GrowingEvictingQueue.INITIAL_CAPACITY ? new GrowingEvictingQueue<>(maxParticles) : particles;
    }
}
*///?}
