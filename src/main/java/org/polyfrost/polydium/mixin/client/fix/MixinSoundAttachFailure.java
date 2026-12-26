package org.polyfrost.polydium.mixin.client.fix;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.audio.Channel;
import com.mojang.blaze3d.audio.SoundBuffer;
import com.mojang.logging.LogUtils;
import net.minecraft.client.sounds.AudioStream;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Channel.class)
public abstract class MixinSoundAttachFailure {
    @Unique
    private static final Logger polydium$LOGGER = LogUtils.getLogger();

    @WrapMethod(method = "attachStaticBuffer")
    private void polydium$keepPlayingWithoutBuffer(SoundBuffer buffer, Operation<Void> original) {
        try {
            original.call(buffer);
        } catch (IllegalArgumentException e) {
            polydium$LOGGER.warn("Could not play sound", e);
        }
    }

    @WrapMethod(method = "attachBufferStream")
    private void polydium$keepPlayingWithoutStream(AudioStream stream, Operation<Void> original) {
        try {
            original.call(stream);
        } catch (IllegalArgumentException e) {
            polydium$LOGGER.warn("Could not play sound", e);
        }
    }
}
