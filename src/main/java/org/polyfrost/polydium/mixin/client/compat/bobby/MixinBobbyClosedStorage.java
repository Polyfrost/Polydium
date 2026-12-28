package org.polyfrost.polydium.mixin.client.compat.bobby;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletionException;

@Mixin(targets = "de.johni0702.minecraft.bobby.util.LimitedExecutor", remap = false)
public abstract class MixinBobbyClosedStorage {
    @WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Ljava/lang/Runnable;run()V"), require = 0)
    private void polydium$dropCancelledJob(Runnable job, Operation<Void> original) {
        try {
            original.call(job);
        } catch (CancellationException | CompletionException e) {
            if (!(e instanceof CancellationException) && !(e.getCause() instanceof CancellationException))
                throw e;
        }
    }
}
