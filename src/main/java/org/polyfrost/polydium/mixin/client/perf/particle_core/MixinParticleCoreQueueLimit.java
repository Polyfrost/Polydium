package org.polyfrost.polydium.mixin.client.perf.particle_core;

import org.polyfrost.polydium.client.perf.BoundedParticleDeque;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

//? if >= 1.21.10 {
import net.minecraft.client.particle.ParticleGroup;
//?} else {
/*import com.bawnorton.mixinsquared.TargetHandler;
import com.google.common.collect.EvictingQueue;
import me.fzzyhmstrs.particle_core.PcConfig;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;

import java.util.Queue;
import java.util.function.Function;
*///?}
//? if >= 1.21.10 && < 26.2 {
/*import com.google.common.collect.EvictingQueue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Queue;
*///?}

//? if >= 26.2 {
@Mixin(ParticleGroup.class)
public abstract class MixinParticleCoreQueueLimit {
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/util/ArrayDeque;<init>(I)V"))
    private int polydium$startSmall(int capacity) {
        return Math.min(capacity, BoundedParticleDeque.START_SIZE);
    }
}
//?} else if >= 1.21.10 {
/*// Above the default 1000, so the limit already has Polytone's multiplier
@Mixin(value = ParticleGroup.class, priority = 1500)
public abstract class MixinParticleCoreQueueLimit<P extends Particle> {
    @Shadow
    @Final
    @Mutable
    protected Queue<P> particles;

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/EvictingQueue;create(I)Lcom/google/common/collect/EvictingQueue;"))
    private int polydium$startSmall(int limit, @Share("limit") LocalIntRef configured) {
        configured.set(limit);
        return Math.min(limit, BoundedParticleDeque.START_SIZE);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void polydium$growOnDemand(CallbackInfo ci, @Share("limit") LocalIntRef configured) {
        int limit = configured.get();
        // AsyncParticles puts its own thread-safe queue here, which has to stay
        if (limit > BoundedParticleDeque.START_SIZE && particles instanceof EvictingQueue)
            particles = new BoundedParticleDeque<>(limit);
    }
}
*///?} else {
/*// Above Particle Core's own 100000, so its handler is there to hook
@Mixin(value = ParticleEngine.class, priority = 200004)
public abstract class MixinParticleCoreQueueLimit {
    // Particle Core's COUNT setting can turn the handler off, and the limit is not used then
    @TargetHandler(mixin = "me.fzzyhmstrs.particle_core.mixins.ParticleManagerCountMixin", name = "particle_core_particleCount")
    @ModifyArg(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Ljava/util/Map;computeIfAbsent(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;"), index = 1, require = 0, expect = 0)
    private Function<Object, Queue<Particle>> polydium$growOnDemand(Function<Object, Queue<Particle>> factory) {
        return type -> {
            int limit = PcConfig.INSTANCE.getImpl().getMaxParticlesPerSheet().get();
            return limit > BoundedParticleDeque.START_SIZE ? new BoundedParticleDeque<>(limit) : EvictingQueue.create(limit);
        };
    }
}
*///?}
