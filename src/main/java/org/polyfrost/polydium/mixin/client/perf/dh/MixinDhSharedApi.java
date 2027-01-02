package org.polyfrost.polydium.mixin.client.perf.dh;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** The thread that calls System.gc() waits for the whole collection, even with a concurrent collector. */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.api.internal.SharedApi", remap = false)
public class MixinDhSharedApi {
    @WrapOperation(method = "setDhWorld", at = @At(value = "INVOKE", target = "Ljava/lang/System;gc()V"), require = 0)
    private static void polydium$leaveGcInBackground(Operation<Void> original) {
        Thread thread = new Thread(original::call, "Polydium DH leave GC");
        thread.setDaemon(true);
        thread.start();
    }
}
