package org.polyfrost.polydium.mixin.client.compat.bobby;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.nbt.CompoundTag;
import org.polyfrost.polydium.compat.BobbyClosableStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

@Mixin(targets = "de.johni0702.minecraft.bobby.FakeChunkStorage", remap = false)
public abstract class MixinBobbyStorageClose implements BobbyClosableStorage {
    @Unique
    private final CompletableFuture<Void> polydium$closed = new CompletableFuture<>();

    @Unique
    private final CompletableFuture<Optional<CompoundTag>> polydium$cancelledRead = new CompletableFuture<>();

    @Inject(method = "close", at = @At("HEAD"))
    private void polydium$releaseWaitingJobs(CallbackInfo ci) {
        this.polydium$closed.complete(null);
        this.polydium$cancelledRead.completeExceptionally(new CancellationException("Bobby's chunk storage was closed"));
    }

    @ModifyExpressionValue(method = "loadTag*", at = @At(value = "INVOKE", target = "Ljava/util/concurrent/CompletableFuture;thenApply(Ljava/util/function/Function;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<Optional<CompoundTag>> polydium$cancelWhenClosed(CompletableFuture<Optional<CompoundTag>> read) {
        return this.polydium$cancelledRead.applyToEither(read, Function.identity());
    }

    @Override
    public CompletableFuture<Void> polydium$orClosed(CompletableFuture<Void> sync) {
        return this.polydium$closed.applyToEither(sync, Function.identity());
    }
}
