package org.polyfrost.polydium.mixin.client.perf.dh;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.polyfrost.polydium.client.perf.DhShutdown;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** With a run time ratio below 1, workers sleep after each task for as long as the ratio asks. */
@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.util.threading.RateLimitedThreadPoolExecutor", remap = false)
public class MixinDhRateLimitedThreadPool {
    @WrapOperation(method = "afterExecute", at = @At(value = "INVOKE", target = "Ljava/lang/Thread;sleep(J)V"), require = 0)
    private void polydium$wakeOnShutdown(long millis, Operation<Void> original) throws InterruptedException {
        DhShutdown.sleep(millis);
        original.call(0L);
    }
}
