package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

//? if >= 1.21.1 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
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

    @WrapMethod(method = "cleanup")
    private void polydium$keepDevice(Operation<Void> original) {
        this.polydium$deviceKept = AudioDeviceReuse.reloading && this.polydium$opened && !this.isCurrentDeviceDisconnected();
        if (!this.polydium$deviceKept) {
            original.call();
        }
    }

    //? if >= 26.1 {
    @WrapMethod(method = "init")
    private void polydium$reuseDevice(String preferredDevice, DeviceList currentDevices, boolean useHrtf, Operation<Void> original) {
    //?} else {
    /*@WrapMethod(method = "init")
    private void polydium$reuseDevice(String preferredDevice, boolean useHrtf, Operation<Void> original) {
    String currentDevices = Library.getDefaultDeviceName();
    *///?}
        if (this.polydium$deviceKept) {
            this.polydium$deviceKept = false;
            if (Objects.equals(preferredDevice, this.polydium$openedPreferredDevice) && Objects.equals(currentDevices, this.polydium$openedDevices) && useHrtf == this.polydium$openedHrtf
                    && !this.isCurrentDeviceDisconnected() && ALC10.alcMakeContextCurrent(this.context) && ALC10.alcGetError(this.currentDevice) == ALC10.ALC_NO_ERROR && AL10.alGetError() == AL10.AL_NO_ERROR) {
                return;
            }
            this.polydium$opened = false;
            ((Library) (Object) this).cleanup();
        }
        this.polydium$opened = false;
        //? if >= 26.1 {
        original.call(preferredDevice, currentDevices, useHrtf);
        //?} else {
        /*original.call(preferredDevice, useHrtf);
        *///?}
        this.polydium$opened = true;
        this.polydium$openedPreferredDevice = preferredDevice;
        this.polydium$openedDevices = currentDevices;
        this.polydium$openedHrtf = useHrtf;
    }
}
//?}
