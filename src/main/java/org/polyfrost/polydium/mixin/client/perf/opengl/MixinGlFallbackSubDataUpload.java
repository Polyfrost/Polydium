package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 26.2 {
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
//? if >= 26.3 {
import com.mojang.renderpearl.api.buffers.TransientMemory;
//?} else {
/*import com.mojang.blaze3d.systems.TransientMemory;
*///?}
import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import com.mojang.renderpearl.backend.opengl.GlBuffer;
import com.mojang.renderpearl.backend.opengl.GlTransientMemory;
import net.minecraft.util.Mth;
//? if >= 26.4 {
import org.polyfrost.lint.annotations.AllowInjector;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.ByteBuffer;
import java.util.List;

@Mixin(targets = /*? if >= 26.3 {*/"com.mojang.renderpearl.backend.opengl.GlTransientMemory$Fallback"/*?} else {*//*"com.mojang.blaze3d.opengl.GlTransientMemory$Fallback"*//*?}*/)
public abstract class MixinGlFallbackSubDataUpload {
    @Unique
    private static final long polydium$MAX_SUB_DATA_BYTES = 64 * 1024;

    //? if >= 26.4 {
    @AllowInjector.CancellableInject(reason = "The rest of the method is the map/unmap upload this replaces, and the context must be current first")
    @Inject(method = "uploadGpu", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlDevice;ensureCurrent()V", shift = At.Shift.AFTER), cancellable = true)
    //?} else {
    /*@Inject(method = "uploadGpu", at = @At("HEAD"), cancellable = true)
    *///?}
    private void polydium$uploadWithSubData(List<ByteBuffer> data, long alignment, int usage, long minimumAllocation, long elementSize, CallbackInfoReturnable<GpuBufferSlice> cir) {
        long totalSize = 0L;
        for (int i = 0; i < data.size(); i++) {
            totalSize += data.get(i).remaining();
            totalSize = Mth.roundToward(totalSize, alignment);
        }
        if (totalSize > polydium$MAX_SUB_DATA_BYTES) return;

        GpuBufferSlice slice = ((TransientMemory) this).allocateGpu(totalSize, alignment, usage);
        int handle = ((GlBuffer) slice.buffer()).handle();
        DirectStateAccess dsa = ((GlTransientMemory) (Object) this).dsa;
        long offset = 0L;
        for (int i = 0; i < data.size(); i++) {
            ByteBuffer buffer = data.get(i);
            if (buffer.hasRemaining()) dsa.bufferSubData(handle, slice.offset() + offset, buffer, usage);
            offset = Mth.roundToward(offset + buffer.remaining(), alignment);
        }
        cir.setReturnValue(slice);
    }
}
//?}
