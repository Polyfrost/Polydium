package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.1 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.audio.Library;
//? if >= 1.21.11 {
import net.minecraft.util.Util;
//?} else
/*import net.minecraft.Util;*/
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Vanilla polls OpenAL for device loss every client tick on the render thread, and on some drivers that call
 * blocks for milliseconds. The poll runs on the IO pool instead, as vanilla's own default-device check already
 * does against the same device; OpenAL Soft validates device handles under its list lock.
 */
@Mixin(SoundEngine.class)
public abstract class MixinSoundDevicePoll {
    @Unique
    private final AtomicBoolean polydium$pollInFlight = new AtomicBoolean();

    // Bumped on every reload, so a result for a device that was closed or replaced since is ignored.
    @Unique
    private volatile int polydium$deviceGeneration;

    @Unique
    private volatile int polydium$lostGeneration = -1;

    @Inject(method = "reload", at = @At("HEAD"))
    private void polydium$invalidateDevicePoll(CallbackInfo ci) {
        this.polydium$deviceGeneration++;
    }

    @WrapOperation(method = "shouldChangeDevice", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/audio/Library;isCurrentDeviceDisconnected()Z"))
    private boolean polydium$pollDeviceOffThread(Library library, Operation<Boolean> original) {
        int generation = this.polydium$deviceGeneration;
        if (this.polydium$lostGeneration == generation) {
            this.polydium$lostGeneration = -1;
            return true;
        }
        if (this.polydium$pollInFlight.compareAndSet(false, true)) {
            try {
                Util.ioPool().execute(() -> {
                    try {
                        if (original.call(library)) {
                            this.polydium$lostGeneration = generation;
                        }
                    } finally {
                        this.polydium$pollInFlight.set(false);
                    }
                });
            } catch (RejectedExecutionException e) {
                this.polydium$pollInFlight.set(false);
            }
        }
        return false;
    }
}
//?}
