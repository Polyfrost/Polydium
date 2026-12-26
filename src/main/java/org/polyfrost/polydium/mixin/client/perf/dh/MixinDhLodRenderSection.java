package org.polyfrost.polydium.mixin.client.perf.dh;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.client.perf.DhShutdown;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.CompletableFuture;

@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.render.QuadTree.LodRenderSection", remap = false)
public class MixinDhLodRenderSection {
    @Inject(method = "/^lambda\\$uploadRenderDataToGpuAsync\\$\\d+$/ desc=/^\\(Ljava\\/util\\/concurrent\\/CompletableFuture;\\)V$/", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$skipAfterShutdown(CompletableFuture<Void> future, CallbackInfo ci) {
        if (DhShutdown.stopping()) {
            future.cancel(true);
            ci.cancel();
        }
    }

    // Cancelling the section's future makes DH free the buffers itself once the abandoned upload finishes
    @WrapOperation(method = "/^lambda\\$uploadRenderDataToGpuAsync\\$\\d+$/ desc=/^\\(Ljava\\/util\\/concurrent\\/CompletableFuture;\\)V$/", at = @At(value = "INVOKE", target = "Ljava/util/concurrent/CompletableFuture;join()Ljava/lang/Object;"), require = 0)
    private @Nullable Object polydium$leaveOnShutdown(CompletableFuture<?> upload, Operation<Object> original, CompletableFuture<Void> future, @Share("abandoned") LocalRef<CompletableFuture<?>> abandoned) {
        if (DhShutdown.awaitUpload(upload))
            return original.call(upload);
        future.cancel(true);
        abandoned.set(upload);
        return null;
    }

    // The abandoned upload still reads these pooled buffers
    @SuppressWarnings("FutureReturnValueIgnored") // closing is all that is left to do
    @WrapOperation(method = "/^lambda\\$uploadRenderDataToGpuAsync\\$\\d+$/ desc=/^\\(Ljava\\/util\\/concurrent\\/CompletableFuture;\\)V$/", at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/core/util/objects/pooling/PhantomArrayList/PhantomArrayListCheckout;close()V"), require = 0)
    private void polydium$closeAfterUpload(@Coerce Object checkout, Operation<Void> original, @Share("abandoned") LocalRef<CompletableFuture<?>> abandoned) {
        @Nullable
        CompletableFuture<?> upload = abandoned.get();
        if (upload == null)
            original.call(checkout);
        else
            upload.whenComplete((result, error) -> original.call(checkout));
    }
}
