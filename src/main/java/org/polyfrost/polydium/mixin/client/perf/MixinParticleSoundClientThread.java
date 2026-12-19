package org.polyfrost.polydium.mixin.client.perf;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
//? if < 1.21.5
/*import net.minecraft.world.entity.player.Player;*/
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

@Mixin(value = ClientLevel.class, priority = 1100)
public abstract class MixinParticleSoundClientThread {
    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @Unique
    private boolean polydium$handOff(Runnable call) {
        Minecraft client = Minecraft.getInstance();
        if (client.isSameThread())
            return false;
        client.execute(() -> {
            if (client.level == (Object) this)
                call.run();
        });
        return true;
    }

    @WrapMethod(method = "playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V")
    private void polydium$inline$playOnClientThread(double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch, boolean distanceDelay, Operation<Void> original) {
        if (!polydium$handOff(() -> ((ClientLevel) (Object) this).playLocalSound(x, y, z, sound, source, volume, pitch, distanceDelay)))
            original.call(x, y, z, sound, source, volume, pitch, distanceDelay);
    }

    @WrapMethod(method = "playLocalSound(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V")
    private void polydium$inline$playEntityOnClientThread(Entity entity, SoundEvent sound, SoundSource source, float volume, float pitch, Operation<Void> original) {
        if (!polydium$handOff(() -> ((ClientLevel) (Object) this).playLocalSound(entity, sound, source, volume, pitch)))
            original.call(entity, sound, source, volume, pitch);
    }

    //? if >= 1.21.5 {
    @WrapMethod(method = "playPlayerSound")
    private void polydium$inline$playPlayerOnClientThread(SoundEvent sound, SoundSource source, float volume, float pitch, Operation<Void> original) {
        if (!polydium$handOff(() -> ((ClientLevel) (Object) this).playPlayerSound(sound, source, volume, pitch)))
            original.call(sound, source, volume, pitch);
    }

    @WrapMethod(method = "playSeededSound(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V")
    private void polydium$inline$playSeededEntityOnClientThread(Entity except, Entity entity, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed, Operation<Void> original) {
    //?} else {
    /*@WrapMethod(method = "playSeededSound(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V")
    private void polydium$inline$playSeededEntityOnClientThread(Player except, Entity entity, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed, Operation<Void> original) {
    *///?}
        if (!polydium$handOff(() -> ((ClientLevel) (Object) this).playSeededSound(except, entity, sound, source, volume, pitch, seed)))
            original.call(except, entity, sound, source, volume, pitch, seed);
    }

    @WrapMethod(method = "playSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZJ)V")
    private void polydium$inline$playSeededOnClientThread(double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch, boolean distanceDelay, long seed, Operation<Void> original) {
        if (!polydium$handOff(() -> this.playSound(x, y, z, sound, source, volume, pitch, distanceDelay, seed)))
            original.call(x, y, z, sound, source, volume, pitch, distanceDelay, seed);
    }

    @Shadow
    private void playSound(double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch, boolean distanceDelay, long seed) {
        throw new AssertionError();
    }

    @WrapMethod(method = "addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V")
    private void polydium$inline$addOnClientThread(ParticleOptions particle, double x, double y, double z, double xd, double yd, double zd, Operation<Void> original) {
        if (!polydium$handOff(() -> ((ClientLevel) (Object) this).addParticle(particle, x, y, z, xd, yd, zd)))
            original.call(particle, x, y, z, xd, yd, zd);
    }

    //? if >= 1.21.4 {
    @WrapMethod(method = "addParticle(Lnet/minecraft/core/particles/ParticleOptions;ZZDDDDDD)V")
    private void polydium$inline$addFlagsOnClientThread(ParticleOptions particle, boolean overrideLimiter, boolean alwaysShow, double x, double y, double z, double xd, double yd, double zd, Operation<Void> original) {
        if (!polydium$handOff(() -> ((ClientLevel) (Object) this).addParticle(particle, overrideLimiter, alwaysShow, x, y, z, xd, yd, zd)))
            original.call(particle, overrideLimiter, alwaysShow, x, y, z, xd, yd, zd);
    }
    //?} else {
    /*@WrapMethod(method = "addParticle(Lnet/minecraft/core/particles/ParticleOptions;ZDDDDDD)V")
    private void polydium$inline$addFlagOnClientThread(ParticleOptions particle, boolean overrideLimiter, double x, double y, double z, double xd, double yd, double zd, Operation<Void> original) {
        if (!polydium$handOff(() -> ((ClientLevel) (Object) this).addParticle(particle, overrideLimiter, x, y, z, xd, yd, zd)))
            original.call(particle, overrideLimiter, x, y, z, xd, yd, zd);
    }
    *///?}

    @WrapMethod(method = "addAlwaysVisibleParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V")
    private void polydium$inline$addAlwaysVisibleOnClientThread(ParticleOptions particle, double x, double y, double z, double xd, double yd, double zd, Operation<Void> original) {
        if (!polydium$handOff(() -> ((ClientLevel) (Object) this).addAlwaysVisibleParticle(particle, x, y, z, xd, yd, zd)))
            original.call(particle, x, y, z, xd, yd, zd);
    }

    @WrapMethod(method = "addAlwaysVisibleParticle(Lnet/minecraft/core/particles/ParticleOptions;ZDDDDDD)V")
    private void polydium$inline$addAlwaysVisibleFlagOnClientThread(ParticleOptions particle, boolean overrideLimiter, double x, double y, double z, double xd, double yd, double zd, Operation<Void> original) {
        if (!polydium$handOff(() -> ((ClientLevel) (Object) this).addAlwaysVisibleParticle(particle, overrideLimiter, x, y, z, xd, yd, zd)))
            original.call(particle, overrideLimiter, x, y, z, xd, yd, zd);
    }
}
