package org.polyfrost.polydium.mixin.client.perf.dh;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Forces a full GC on the render thread, which stops the game for longer the bigger the heap is. */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.api.internal.SharedApi", remap = false)
public class MixinDhSharedApi {
    @WrapWithCondition(method = "setDhWorld", at = @At(value = "INVOKE", target = "Ljava/lang/System;gc()V"), require = 0)
    private static boolean polydium$skipLeaveGc() {
        return false;
    }
}
