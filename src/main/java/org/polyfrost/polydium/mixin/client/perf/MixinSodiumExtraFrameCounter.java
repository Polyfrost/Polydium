package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.polyfrost.polydium.client.perf.FrameStats;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "me.flashyreese.mods.sodiumextra.client.FrameCounter", remap = false)
public abstract class MixinSodiumExtraFrameCounter {
    @Unique
    private static final long IDLE_NANOS = 2_000_000_000L;

    @SuppressWarnings("UnusedVariable") // write-only shadow: setting it updates the target's own state
    @Shadow
    private double cachedSmoothFps;
    @SuppressWarnings("UnusedVariable") // write-only shadow: setting it updates the target's own state
    @Shadow
    private double cachedAverageFps;
    @SuppressWarnings("UnusedVariable") // write-only shadow: setting it updates the target's own state
    @Shadow
    private double cachedOnePercentLowFps;
    @SuppressWarnings("UnusedVariable") // write-only shadow: setting it updates the target's own state
    @Shadow
    private double cachedPointOnePercentLowFps;

    @Unique
    private @Nullable FrameStats polydium$stats;
    @Unique
    private long polydium$lastRead;
    @Unique
    private boolean polydium$readsSeen;
    // markRead goes into every getter that exists, so when all of them do, no read can be missed and
    // Sodium Extra's own onFrame is never needed. Otherwise fall back to it until a read is seen.
    @Unique
    private boolean polydium$readsHooked;

    // not field initialisers: Mixin drops all but the last when the last calls a method on a later line than its annotation
    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void polydium$init(CallbackInfo ci) {
        this.polydium$stats = new FrameStats();
        this.polydium$lastRead = System.nanoTime() - IDLE_NANOS;
        this.polydium$readsHooked = polydium$hasGetters(((Object) this).getClass());
    }

    @SuppressWarnings("ReturnValueIgnored") // called only for its side effect or to check that it exists
    @Unique
    private static boolean polydium$hasGetters(Class<?> type) {
        // A local, not a static field: FrameCounter builds its INSTANCE in its static initializer, before the
        // static fields this mixin adds are set.
        for (String name : new String[]{"getSmoothFps", "getAverageFps", "getOnePercentLowFps", "getPointOnePercentLowFps"}) {
            try {
                type.getDeclaredMethod(name);
            } catch (NoSuchMethodException e) {
                return false;
            }
        }
        return true;
    }

    @Inject(method = {"getSmoothFps", "getAverageFps", "getOnePercentLowFps", "getPointOnePercentLowFps"}, at = @At("HEAD"), remap = false, require = 0)
    private void polydium$markRead(CallbackInfoReturnable<Integer> cir) {
        this.polydium$lastRead = System.nanoTime();
        this.polydium$readsSeen = true;
    }

    @WrapMethod(method = "onFrame", remap = false, require = 0)
    private void polydium$sample(Operation<Void> original) {
        FrameStats stats = this.polydium$stats;
        if (stats == null || (!this.polydium$readsSeen && !this.polydium$readsHooked)) {
            original.call();
            return;
        }

        long now = System.nanoTime();
        if (now - this.polydium$lastRead >= IDLE_NANOS) {
            stats.pause();
            return;
        }

        if (stats.frame(now)) {
            this.cachedSmoothFps = stats.smooth;
            this.cachedAverageFps = stats.average;
            this.cachedOnePercentLowFps = stats.onePercentLow;
            this.cachedPointOnePercentLowFps = stats.pointOnePercentLow;
        }
    }
}
