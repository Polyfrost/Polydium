package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

//? if >= 1.21.1 {
//? if >= 26.1 {
import com.mojang.blaze3d.audio.DeviceList;
//?}
import com.mojang.blaze3d.audio.Library;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.polyfrost.polydium.client.perf.AudioDeviceReuse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Objects;

@Mixin(Library.class)
public abstract class MixinAudioDeviceReuseLibrary {
    @Shadow
    private long currentDevice;

    @Shadow
    private long context;

    @Unique
    private boolean polydium$deviceKept;

    @Unique
    private boolean polydium$opened;
    @Unique
    private @Nullable String polydium$openedPreferredDevice;
    @Unique
    //? if >= 26.1 {
    private @Nullable DeviceList polydium$openedDevices;
    //?} else {
    /*private @Nullable String polydium$openedDevices;
    *///?}
    @Unique
    private boolean polydium$openedHrtf;

    @Shadow
    public abstract boolean isCurrentDeviceDisconnected();

    @Inject(method = "cleanup", at = @At("HEAD"), cancellable = true)
    private void polydium$keepDevice(CallbackInfo ci) {
        this.polydium$deviceKept = AudioDeviceReuse.reloading && this.polydium$opened && !this.isCurrentDeviceDisconnected();
        if (this.polydium$deviceKept) {
            ci.cancel();
        }
    }

    //? if >= 26.1 {
    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private void polydium$reuseDevice(String preferredDevice, DeviceList currentDevices, boolean useHrtf, CallbackInfo ci) {
    //?} else {
    /*@Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private void polydium$reuseDevice(String preferredDevice, boolean useHrtf, CallbackInfo ci) {
    String currentDevices = Library.getDefaultDeviceName();
    *///?}
        if (this.polydium$deviceKept) {
            this.polydium$deviceKept = false;
            if (Objects.equals(preferredDevice, this.polydium$openedPreferredDevice) && Objects.equals(currentDevices, this.polydium$openedDevices) && useHrtf == this.polydium$openedHrtf
                    && !this.isCurrentDeviceDisconnected() && ALC10.alcMakeContextCurrent(this.context) && ALC10.alcGetError(this.currentDevice) == ALC10.ALC_NO_ERROR && AL10.alGetError() == AL10.AL_NO_ERROR) {
                ci.cancel();
                return;
            }
            this.polydium$opened = false;
            ((Library) (Object) this).cleanup();
        }
        this.polydium$opened = false;
        this.polydium$openedPreferredDevice = preferredDevice;
        this.polydium$openedDevices = currentDevices;
        this.polydium$openedHrtf = useHrtf;
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void polydium$markOpened(CallbackInfo ci) {
        this.polydium$opened = true;
    }
}
//?}
