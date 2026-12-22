package org.polyfrost.polydium.mixin.client.perf.malilib;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if >= 26.3 {
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.device.GpuDevice;
//?} else {
/*import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.GpuDevice;
*///?}
import org.polyfrost.polydium.client.perf.MalilibBufferPool;
import org.polyfrost.polydium.client.perf.PerfClock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Supplier;

@Pseudo
@Mixin(targets = "fi.dy.masa.malilib.render.RenderContext", remap = false)
public abstract class MixinMalilibBufferPool {
    @Unique
    private static final MalilibBufferPool<GpuBuffer> polydium$pool = new MalilibBufferPool<>(GpuBuffer::close);

    //? if >= 26.3 {
    @WrapOperation(method = "upload*", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/device/GpuDevice;createBuffer(Ljava/util/function/Supplier;IJ)Lcom/mojang/renderpearl/api/buffers/GpuBuffer;"), require = 0, expect = 0)
    //?} else {
    /*@WrapOperation(method = "upload*", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/GpuDevice;createBuffer(Ljava/util/function/Supplier;IJ)Lcom/mojang/blaze3d/buffers/GpuBuffer;"), require = 0, expect = 0)
    *///?}
    private GpuBuffer polydium$takeBuffer(GpuDevice device, Supplier<String> name, int usage, long size, Operation<GpuBuffer> original) {
        GpuBuffer pooled = polydium$pool.take(size, PerfClock.frame);
        return pooled != null ? pooled : original.call(device, name, usage, size);
    }

    //? if >= 26.3 {
    @WrapWithCondition(method = "reset", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/buffers/GpuBuffer;close()V", ordinal = 0), require = 0, expect = 0)
    //?} else {
    /*@WrapWithCondition(method = "reset", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/buffers/GpuBuffer;close()V", ordinal = 0), require = 0, expect = 0)
    *///?}
    private boolean polydium$releaseBuffer(GpuBuffer buffer) {
        return buffer.isClosed() || !polydium$pool.release(buffer, buffer.size(), PerfClock.frame);
    }
}
//?}
