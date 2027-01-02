package org.polyfrost.polydium.mixin.client.compat.flashback;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

// Global receivers are announced to every server, and Paper kicks players whose mods announce more than 128 channels.
@Pseudo
@Mixin(targets = "com.moulberry.flashback.Flashback", remap = false)
public abstract class MixinFlashbackReplayReceivers {
    @Shadow
    public static boolean isInReplay() {
        throw new AssertionError();
    }

    @AllowInjector.OriginalCall(reason = "Registers the receiver for each replay connection instead of for every server")
    @WrapOperation(
        method = "onInitializeClient",
        at = @At(value = "INVOKE", target = "Lnet/fabricmc/fabric/api/client/networking/v1/ClientPlayNetworking;registerGlobalReceiver"),
        remap = false
    )
    private <T extends CustomPacketPayload> boolean polydium$registerOnlyInReplays(CustomPacketPayload.Type<T> type, ClientPlayNetworking.PlayPayloadHandler<T> handler, Operation<Boolean> original) {
        ClientPlayConnectionEvents.INIT.register((listener, client) -> {
            if (isInReplay()) ClientPlayNetworking.registerReceiver(type, handler);
        });
        return true;
    }
}
