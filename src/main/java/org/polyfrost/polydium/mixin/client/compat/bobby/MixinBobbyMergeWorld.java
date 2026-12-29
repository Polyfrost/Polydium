package org.polyfrost.polydium.mixin.client.compat.bobby;

import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.compat.BobbyMergeTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.concurrent.CompletableFuture;

@Mixin(targets = "de.johni0702.minecraft.bobby.Worlds$World", remap = false)
public abstract class MixinBobbyMergeWorld implements BobbyMergeTarget {
    @Unique
    private int polydium$mergeTarget = NONE;

    @Unique
    private @Nullable CompletableFuture<Void> polydium$queuedSaves;

    @Override
    public int polydium$getMergeTarget() {
        return this.polydium$mergeTarget;
    }

    @Override
    public void polydium$setMergeTarget(int target) {
        this.polydium$mergeTarget = target;
    }

    @Override
    public boolean polydium$areQueuedSavesDone() {
        if (this.polydium$queuedSaves == null)
            this.polydium$queuedSaves = CompletableFuture.runAsync(() -> {}, BobbySaveExecutorAccessor.polydium$getSaveExecutor());
        return this.polydium$queuedSaves.isDone();
    }
}
