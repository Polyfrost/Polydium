package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

//? if >= 1.21.1 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.polyfrost.polydium.client.perf.PerfClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.lang.ref.WeakReference;

@Mixin(Minecraft.class)
public class MixinGlowSpectatorCache {
    @Unique
    private long polydium$spectatorFrame = -1L;
    // weak, as a player keeps its whole level in memory after leaving
    @Unique
    private @Nullable WeakReference<LocalPlayer> polydium$spectatorPlayer;
    @Unique
    private boolean polydium$spectator;

    @WrapOperation(
            method = "shouldEntityAppearGlowing",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isSpectator()Z")
    )
    private boolean polydium$spectatorOncePerFrame(LocalPlayer player, Operation<Boolean> original) {
        if (!((Minecraft) (Object) this).isSameThread()) {
            return original.call(player);
        }
        long frame = PerfClock.frame;
        boolean samePlayer = this.polydium$spectatorPlayer != null && this.polydium$spectatorPlayer.refersTo(player);
        if (frame == this.polydium$spectatorFrame && samePlayer) {
            return this.polydium$spectator;
        }
        boolean spectator = original.call(player);
        this.polydium$spectatorFrame = frame;
        if (!samePlayer) {
            this.polydium$spectatorPlayer = new WeakReference<>(player);
        }
        this.polydium$spectator = spectator;
        return spectator;
    }
}
//?}
