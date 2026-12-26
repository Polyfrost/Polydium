package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

//? if >= 1.21.8 && < 26.2 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GpuBuffer.class)
public abstract class MixinWholeBufferSlice {
    @Unique
    private @Nullable GpuBufferSlice polydium$wholeSlice;

    @WrapOperation(method = "slice()Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;", at = @At(value = "NEW", target = "com/mojang/renderpearl/api/buffers/GpuBufferSlice"))
    private GpuBufferSlice polydium$cachedWholeSlice(GpuBuffer buffer, long offset, long length, Operation<GpuBufferSlice> original) {
        GpuBufferSlice slice = this.polydium$wholeSlice;
        if (slice == null) {
            this.polydium$wholeSlice = slice = original.call(buffer, offset, length);
        }
        return slice;
    }
}
*///?}
