package org.polyfrost.polydium.mixin.client.compat.bobby;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.nbt.CompoundTag;
import org.polyfrost.polydium.compat.BobbyMergeCopy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@Mixin(targets = "de.johni0702.minecraft.bobby.Worlds$ComputeLegacyFingerprintJob", remap = false)
public abstract class MixinBobbyDamagedChunk {
    @ModifyExpressionValue(method = "run", at = @At(value = "INVOKE", target = "Lde/johni0702/minecraft/bobby/FakeChunkStorage;loadTag"))
    private CompletableFuture<Optional<CompoundTag>> polydium$skipCorruptChunk(CompletableFuture<Optional<CompoundTag>> read) {
        return BobbyMergeCopy.corruptAsMissing(read);
    }
}
