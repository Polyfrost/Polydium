package org.polyfrost.polydium.mixin.client.perf.sodium.vulkan;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.caffeinemc.mods.sodium.client.gl.buffer.GlBufferStreamer", remap = false)
public class MixinVulkanSodium08ChunkFades {
    @SuppressWarnings("UnusedVariable") // write-only shadow: setting it updates the target's own state
    @Shadow
    private boolean requiresFlush;

    // Sodium only uploads its zeroed chunk fade table once a fade time is written. New buffers can start out with
    // leftover memory, so regions first filled by already-built sections (e.g. a block placed in empty air or a crater
    // into solid ground) would otherwise read garbage fade times and render entirely in the fog color.
    @Inject(method = "<init>", at = @At("RETURN"))
    private void polydium$uploadInitialFades(CallbackInfo ci) {
        this.requiresFlush = true;
    }
}
