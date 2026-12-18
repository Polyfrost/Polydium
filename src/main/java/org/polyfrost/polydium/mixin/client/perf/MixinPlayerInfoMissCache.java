package org.polyfrost.polydium.mixin.client.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.UUID;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import org.polyfrost.polydium.client.perf.PerfClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

// Vanilla only caches a found PlayerInfo, so players missing from the tab list (NPCs, some servers' local player)
// hash their UUID on every isSpectator/getSkin call. Retry the lookup at most once per frame instead.
@Mixin(AbstractClientPlayer.class)
public abstract class MixinPlayerInfoMissCache {
    @Unique
    private long polydium$missFrame = -1L;

    @WrapOperation(method = "getPlayerInfo", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;getPlayerInfo(Ljava/util/UUID;)Lnet/minecraft/client/multiplayer/PlayerInfo;"))
    private PlayerInfo polydium$lookupOncePerFrame(ClientPacketListener connection, UUID id, Operation<PlayerInfo> original) {
        long frame = PerfClock.frame;
        if (frame == this.polydium$missFrame) {
            return null;
        }
        PlayerInfo info = original.call(connection, id);
        if (info == null) {
            this.polydium$missFrame = frame;
        }
        return info;
    }
}
