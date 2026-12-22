package org.polyfrost.polydium.mixin.client.perf.nochatreports;

import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.client.perf.NoChatReportsKeys;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

// No Chat Reports blocks startup on the signing key request. MixinNoChatReportsSigningKeys waits at the first read instead.
@Mixin(value = Minecraft.class, priority = 1500)
public abstract class MixinNoChatReportsStartupWait {
    @TargetHandler(mixin = "com.aizistral.nochatreports.common.mixins.client.MixinMinecraft", name = "onConstructed")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Ljava/util/concurrent/CompletableFuture;join()Ljava/lang/Object;", remap = false), require = 0, expect = 0)
    private Object polydium$deferKeyWait(CompletableFuture<?> keyPair, Operation<Object> original) {
        if (keyPair.isDone()) return original.call(keyPair);
        NoChatReportsKeys.defer(keyPair);
        return Optional.empty();
    }
}
