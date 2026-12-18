package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.10 && < 26.2 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.core.particles.ParticleLimit;
import org.polyfrost.polydium.client.perf.ParticleReservoir;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ParticleEngine.class)
public abstract class MixinParticleReservoirCap {
    @Shadow protected abstract void updateCount(ParticleLimit limit, int change);

    @WrapOperation(method = "tick", require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/ParticleGroup;add(Lnet/minecraft/client/particle/Particle;)V"))
    private void polydium$reservoirCap(ParticleGroup<?> group, Particle particle, Operation<Void> original) {
        if (ParticleReservoir.accepts(group.getAll())) {
            original.call(group, particle);
        } else {
            particle.getParticleLimit().ifPresent(limit -> this.updateCount(limit, -1));
        }
    }
}
*///?} else if < 1.21.10 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleGroup;
import org.polyfrost.polydium.client.perf.ParticleReservoir;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Queue;

@Mixin(ParticleEngine.class)
public abstract class MixinParticleReservoirCap {
    @Shadow
    private void updateCount(ParticleGroup group, int change) {
        throw new AssertionError();
    }

    @WrapOperation(method = "tick", require = 0, at = @At(value = "INVOKE", target = "Ljava/util/Queue;add(Ljava/lang/Object;)Z"))
    private boolean polydium$reservoirCap(Queue<Particle> particles, Object particle, Operation<Boolean> original) {
        if (ParticleReservoir.accepts(particles)) {
            return original.call(particles, particle);
        }
        ((Particle) particle).getParticleGroup().ifPresent(group -> this.updateCount(group, -1));
        return false;
    }
}
*///?}
