package org.polyfrost.polydium.mixin.client.perf.dh;

import org.polyfrost.polydium.client.perf.DhShutdown;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * DH checks this between generation steps, but only interrupts its workers after waiting 5 seconds for them.
 * The generation tasks are already cancelled when the pool stops, so an unfinished group is never saved.
 */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.common.wrappers.worldGeneration.DhChunkGenerator", remap = false)
public class MixinDhChunkGenerator {
    @Inject(method = "throwIfThreadInterrupted", at = @At("HEAD"), require = 0)
    private static void polydium$stopOnShutdown(CallbackInfo ci) throws InterruptedException {
        if (DhShutdown.stopping())
            throw new InterruptedException("Distant Horizons is shutting down");
    }
}
