package org.polyfrost.polydium.mixin.client.perf.punchy;

import org.jspecify.annotations.Nullable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

import java.lang.ref.WeakReference;

@Pseudo
@Mixin(targets = "punchy.client.state.MovementStateMachine", remap = false)
public class MixinPunchySlimeCheckCache {
    // weak, as a player keeps its whole level in memory after leaving
    @Unique
    private static @Nullable WeakReference<LocalPlayer> polydium$slimePlayer;
    @Unique
    private static int polydium$slimeTick = Integer.MIN_VALUE;
    @Unique
    private static boolean polydium$slimeBelow;

    @AllowInjector.OriginalCall(reason = "Caches the whole result, so other mods' changes to it are in the cached value")
    @WrapMethod(method = "isStandingOnSlime", remap = false, require = 0)
    private static boolean polydium$cachedSlimeCheck(LocalPlayer player, Operation<Boolean> original) {
        boolean samePlayer = polydium$slimePlayer != null && polydium$slimePlayer.refersTo(player);
        if (!samePlayer || player.tickCount != polydium$slimeTick) {
            polydium$slimeBelow = original.call(player);
            if (!samePlayer) {
                polydium$slimePlayer = new WeakReference<>(player);
            }
            polydium$slimeTick = player.tickCount;
        }
        return polydium$slimeBelow;
    }
}
