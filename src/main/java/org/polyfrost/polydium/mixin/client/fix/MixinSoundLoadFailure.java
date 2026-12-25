package org.polyfrost.polydium.mixin.client.fix;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.audio.Channel;
import com.mojang.logging.LogUtils;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@Mixin(SoundEngine.class)
public abstract class MixinSoundLoadFailure {
    @Unique
    private static final Logger polydium$LOGGER = LogUtils.getLogger();
    @Unique
    private static final Set<String> polydium$failedSounds = ConcurrentHashMap.newKeySet();

    /**
     * Vanilla only plays the channel once the sound file has loaded. When loading fails the channel stays in
     * AL_INITIAL, which never counts as stopped, so it is never released. Playing a source without a buffer
     * moves it straight to AL_STOPPED.
     */
    @WrapOperation(method = "play", at = @At(value = "INVOKE", target = "Ljava/util/concurrent/CompletableFuture;thenAccept(Ljava/util/function/Consumer;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<Void> polydium$releaseChannelOnFailure(CompletableFuture<?> audio, Consumer<?> attach, Operation<CompletableFuture<Void>> original, @Local Sound sound, @Local ChannelAccess.ChannelHandle handle) {
        audio.exceptionally(error -> {
            if (polydium$failedSounds.add(sound.getPath().toString())) {
                polydium$LOGGER.warn("Could not load sound {}", sound.getPath(), error);
            }
            handle.execute(Channel::play);
            return null;
        });
        return original.call(audio, attach);
    }
}
