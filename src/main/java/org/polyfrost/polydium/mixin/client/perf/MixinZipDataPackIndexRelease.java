package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.1 {
import net.minecraft.server.ReloadableServerResources;
import org.polyfrost.polydium.client.perf.ZipPackIndex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

@Mixin(ReloadableServerResources.class)
public abstract class MixinZipDataPackIndexRelease {
    @Inject(method = "loadResources", at = @At("RETURN"))
    private static void polydium$releaseIndexes(CallbackInfoReturnable<CompletableFuture<ReloadableServerResources>> cir) {
        ZipPackIndex.clearWhenDone(cir.getReturnValue());
    }
}
//?}
