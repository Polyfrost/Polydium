package org.polyfrost.polydium.mixin.client.compat.bobby;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import org.polyfrost.polydium.compat.BobbyChunkStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@Mixin(targets = "de.johni0702.minecraft.bobby.FakeChunkStorage", remap = false)
public abstract class MixinBobbyChunkStorage implements BobbyChunkStorage {
    @Shadow
    public abstract CompletableFuture<Optional<CompoundTag>> loadTag(ChunkPos pos);

    @Override
    public CompletableFuture<Optional<CompoundTag>> polydium$load(ChunkPos pos) {
        return this.loadTag(pos);
    }
}
