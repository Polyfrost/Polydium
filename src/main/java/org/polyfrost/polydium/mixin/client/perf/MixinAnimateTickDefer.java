package org.polyfrost.polydium.mixin.client.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.AnimateTickDefer;
//? if >= 1.21.10
import org.polyfrost.polydium.client.perf.ParticleTickOverlap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MixinAnimateTickDefer {
    @Shadow public ClientLevel level;
    @Shadow public MultiPlayerGameMode gameMode;
    @Shadow private volatile boolean pause;

    @Inject(method = "runTick", at = @At("HEAD"))
    private void polydium$runDeferredAnimateTick(boolean advanceGameTime, CallbackInfo ci) {
        if (!AnimateTickDefer.pending())
            return;
        // New particles must not enter a particle tick that is still being finished.
        //? if >= 1.21.10
        ParticleTickOverlap.complete();
        // Disconnecting draws frames that don't advance the game, and before 26.1 the game mode is gone by then while the
        // level is still there. animateTick needs both, so a call still held is dropped.
        AnimateTickDefer.frameStart(advanceGameTime && this.gameMode != null ? this.level : null, this.pause);
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;animateTick(III)V"))
    private void polydium$deferAnimateTick(ClientLevel level, int x, int y, int z, Operation<Void> original) {
        if (PolydiumToggles.animateTickDefer) {
            AnimateTickDefer.hold(level, () -> original.call(level, x, y, z));
        } else {
            AnimateTickDefer.flush(level);
            original.call(level, x, y, z);
        }
    }
}
