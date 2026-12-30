package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.1 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if >= 26.1
import com.mojang.blaze3d.audio.DeviceTracker;
import com.mojang.blaze3d.audio.Library;
//? if >= 1.21.11 {
import net.minecraft.util.Util;
//?} else
/*import net.minecraft.Util;*/
import net.minecraft.client.Options;
import net.minecraft.client.sounds.SoundEngine;
import org.lwjgl.openal.ALC10;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

@Mixin(SoundEngine.class)
public abstract class MixinSoundDevicePoll {
    @Unique
    private static final long POLYDIUM$PROBE_INTERVAL_NANOS = 1_000_000_000L;

    @Shadow
    private boolean loaded;
    @Shadow
    @Final
    private Library library;
    @Shadow
    @Final
    private Options options;
    //? if >= 26.1 {
    @Shadow
    @Final
    private DeviceTracker deviceTracker;
    //?}

    @Unique
    private final AtomicBoolean polydium$pollInFlight = new AtomicBoolean();
    @Unique
    private volatile int polydium$deviceGeneration;

    @Unique
    private volatile int polydium$lostGeneration = -1;

    @Unique
    private volatile boolean polydium$awaitingDevice;
    @Unique
    private long polydium$lastProbeNanos;

    @SuppressWarnings("NonAtomicVolatileUpdate") // only one thread writes it; readers just need visibility
    @Inject(method = "reload", at = @At("HEAD"))
    private void polydium$invalidateDevicePoll(CallbackInfo ci) {
        this.polydium$deviceGeneration++;
    }

    @AllowInjector.OriginalCall(reason = "Vanilla reloads on the render thread every tick while the lost device stays away")
    @WrapMethod(method = "shouldChangeDevice")
    private boolean polydium$awaitLostDevice(Operation<Boolean> original) {
        if (this.loaded) {
            this.polydium$awaitingDevice = false;
        }
        if (!this.polydium$awaitingDevice) {
            return original.call();
        }
        int generation = this.polydium$deviceGeneration;
        if (this.polydium$lostGeneration == generation) {
            this.polydium$lostGeneration = -1;
            return true;
        }
        long now = System.nanoTime();
        if (now - this.polydium$lastProbeNanos >= POLYDIUM$PROBE_INTERVAL_NANOS) {
            this.polydium$lastProbeNanos = now;
            String preferredDevice = this.options.soundDevice().get();
            polydium$pollOffThread(() -> polydium$probeDevice(generation, preferredDevice));
        }
        return false;
    }

    @WrapOperation(method = "shouldChangeDevice", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/audio/Library;isCurrentDeviceDisconnected()Z"))
    private boolean polydium$pollDeviceOffThread(Library library, Operation<Boolean> original) {
        int generation = this.polydium$deviceGeneration;
        if (this.polydium$lostGeneration == generation) {
            this.polydium$lostGeneration = -1;
            this.polydium$awaitingDevice = true;
            this.polydium$lastProbeNanos = System.nanoTime() - POLYDIUM$PROBE_INTERVAL_NANOS;
            return true;
        }
        polydium$pollOffThread(() -> {
            if (original.call(library)) {
                this.polydium$lostGeneration = generation;
            }
        });
        return false;
    }

    @Unique
    private void polydium$pollOffThread(Runnable poll) {
        if (this.polydium$pollInFlight.compareAndSet(false, true)) {
            try {
                Util.ioPool().execute(() -> {
                    try {
                        poll.run();
                    } finally {
                        this.polydium$pollInFlight.set(false);
                    }
                });
            } catch (RejectedExecutionException e) {
                this.polydium$pollInFlight.set(false);
            }
        }
    }

    @Unique
    private void polydium$probeDevice(int generation, String preferredDevice) {
        if (!this.library.isCurrentDeviceDisconnected()) {
            this.polydium$awaitingDevice = false;
            return;
        }
        if (!polydium$canOpenDevice(preferredDevice) || generation != this.polydium$deviceGeneration) {
            return;
        }
        //? if >= 26.1 {
        this.deviceTracker.forceRefresh();
        //?} else
        /*this.library.hasDefaultDeviceChanged();*/
        this.polydium$lostGeneration = generation;
    }

    @Unique
    private static boolean polydium$canOpenDevice(String preferredDevice) {
        long device = preferredDevice.isEmpty() ? 0L : ALC10.alcOpenDevice(preferredDevice);
        if (device == 0L) {
            device = ALC10.alcOpenDevice((CharSequence) null);
        }
        return device != 0L && ALC10.alcCloseDevice(device);
    }
}
//?}
