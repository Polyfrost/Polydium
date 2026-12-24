package org.polyfrost.polydium.mixin.client.compat.flashback;

import java.util.Queue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.moulberry.flashback.playback.ReplayServer", remap = false)
public abstract class MixinReplayServerDrainTasks {
    @Inject(method = /*? if >= 26.1 {*/"stopServer"/*?} else {*//*{"stopServer", "method_3782"}*//*?}*/, at = {@At("HEAD"), @At("RETURN")}, remap = false, require = 0)
    private void polydium$runPendingTasks(CallbackInfo ci) {
        BlockableEventLoopAccessor server = (BlockableEventLoopAccessor) this;
        Queue<Runnable> pending = server.polydium$getPendingRunnables();
        Runnable task;
        while ((task = pending.poll()) != null) {
            server.polydium$doRunTask(task);
        }
    }
}
