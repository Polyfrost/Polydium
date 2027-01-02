package org.polyfrost.polydium.mixin.client.compat.bobby;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(targets = "de.johni0702.minecraft.bobby.LastAccessFile", remap = false)
public interface BobbyLastAccessInvoker {
    @Invoker("touchRegion")
    void polydium$touchRegion(int x, int z);
}
