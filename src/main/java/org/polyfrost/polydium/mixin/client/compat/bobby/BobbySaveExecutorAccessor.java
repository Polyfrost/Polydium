package org.polyfrost.polydium.mixin.client.compat.bobby;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.concurrent.ExecutorService;

@Mixin(targets = "de.johni0702.minecraft.bobby.FakeChunkManager", remap = false)
public interface BobbySaveExecutorAccessor {
    @Accessor("saveExecutor")
    static ExecutorService polydium$getSaveExecutor() {
        throw new AssertionError();
    }
}
