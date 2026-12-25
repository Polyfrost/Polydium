package org.polyfrost.polydium.mixin.client.compat.flashback;

import java.util.Queue;
import net.minecraft.util.thread.BlockableEventLoop;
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
        @SuppressWarnings("unchecked") // ReplayServer extends MinecraftServer, whose queued tasks are run without looking at their type
        BlockableEventLoop<Runnable> server = (BlockableEventLoop<Runnable>) (Object) this;
        Queue<Runnable> pending = server.pendingRunnables;
        Runnable task;
        while ((task = pending.poll()) != null) {
            server.doRunTask(task);
        }
    }
}
