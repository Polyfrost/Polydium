package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 1.21.8 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.nio.ByteBuffer;
import java.util.function.Supplier;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlDevice")
public abstract class MixinGlCreateBufferErrorSync {
    @Unique
    private static final long polydium$CHECKED_SIZE = 1L << 20;

    @WrapOperation(method = "createBuffer(Ljava/util/function/Supplier;IJ)Lcom/mojang/renderpearl/api/buffers/GpuBuffer;",
            at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;clearGlErrors()V"))
    private void polydium$skipClear(Operation<Void> original, Supplier<String> label, int usage, long size) {
        if (size >= polydium$CHECKED_SIZE)
            original.call();
    }

    @WrapOperation(method = "createBuffer(Ljava/util/function/Supplier;IJ)Lcom/mojang/renderpearl/api/buffers/GpuBuffer;",
            at = @At(value = "INVOKE", target = /*? if >= 26.4 {*/"Lorg/lwjgl/opengl/GL33C;glGetError()I"/*?} else {*//*"Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_getError()I"*//*?}*/))
    private int polydium$skipCheck(Operation<Integer> original, Supplier<String> label, int usage, long size) {
        return size >= polydium$CHECKED_SIZE ? original.call() : 0;
    }

    @WrapOperation(method = "createBuffer(Ljava/util/function/Supplier;ILjava/nio/ByteBuffer;)Lcom/mojang/renderpearl/api/buffers/GpuBuffer;",
            at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;clearGlErrors()V"))
    private void polydium$skipClearData(Operation<Void> original, Supplier<String> label, int usage, ByteBuffer data) {
        if (data.remaining() >= polydium$CHECKED_SIZE)
            original.call();
    }

    @WrapOperation(method = "createBuffer(Ljava/util/function/Supplier;ILjava/nio/ByteBuffer;)Lcom/mojang/renderpearl/api/buffers/GpuBuffer;",
            at = @At(value = "INVOKE", target = /*? if >= 26.4 {*/"Lorg/lwjgl/opengl/GL33C;glGetError()I"/*?} else {*//*"Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_getError()I"*//*?}*/))
    private int polydium$skipCheckData(Operation<Integer> original, Supplier<String> label, int usage, ByteBuffer data) {
        return data.remaining() >= polydium$CHECKED_SIZE ? original.call() : 0;
    }
}
//?}
