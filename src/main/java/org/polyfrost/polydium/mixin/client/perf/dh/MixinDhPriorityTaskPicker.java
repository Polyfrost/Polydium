package org.polyfrost.polydium.mixin.client.perf.dh;

import org.polyfrost.polydium.client.perf.DhShutdown;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.util.threading.PriorityTaskPicker", remap = false)
public class MixinDhPriorityTaskPicker {
    @Inject(method = "<init>", at = @At("RETURN"), require = 0)
    private void polydium$poolCreated(CallbackInfo ci) {
        DhShutdown.poolCreated();
    }

    @Inject(method = "shutdownNow", at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/core/util/threading/PriorityTaskPicker$Executor;awaitTermination(JLjava/util/concurrent/TimeUnit;)Z"), require = 0)
    private void polydium$poolStopping(CallbackInfo ci) {
        DhShutdown.poolStopping();
    }
}
