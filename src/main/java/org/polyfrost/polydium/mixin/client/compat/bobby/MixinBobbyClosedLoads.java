package org.polyfrost.polydium.mixin.client.compat.bobby;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

@Mixin(targets = "de.johni0702.minecraft.bobby.FakeChunkManager", remap = false)
public abstract class MixinBobbyClosedLoads {
    @ModifyReturnValue(method = "loadTag(II)Ljava/util/concurrent/CompletableFuture;", at = @At("RETURN"))
    private CompletableFuture<Optional<CompoundTag>> polydium$dropCancelledLoad(CompletableFuture<Optional<CompoundTag>> load) {
        return load.exceptionally(error -> {
            if (error.getCause() instanceof CancellationException)
                return Optional.empty();
            throw error instanceof CompletionException wrapped ? wrapped : new CompletionException(error);
        });
    }
}
