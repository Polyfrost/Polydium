package org.polyfrost.polydium.mixin.client;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if >= 26.4 {
import com.mojang.blaze3d.pipeline.GlslCompiler;
//?} else
//import com.mojang.renderpearl.frontend.shaders.GlslCompiler;
import org.polyfrost.polydium.client.ReservedWordRetry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.nio.ByteBuffer;

@Mixin(GlslCompiler.class)
public abstract class MixinGlslReservedWords {
    //? if >= 26.3 {
    @WrapOperation(method = "compileToSpv", at = @At(value = "INVOKE", target = "Lorg/lwjgl/util/shaderc/Shaderc;shaderc_compile_into_spv(JLjava/nio/ByteBuffer;ILjava/nio/ByteBuffer;Ljava/nio/ByteBuffer;J)J"))
    //?} else {
    /*@WrapOperation(method = "createIntermediary", at = @At(value = "INVOKE", target = "Lorg/lwjgl/util/shaderc/Shaderc;shaderc_compile_into_spv(JLjava/nio/ByteBuffer;ILjava/nio/ByteBuffer;Ljava/nio/ByteBuffer;J)J"))
    *///?}
    private long polydium$retryReservedWords(long compiler, ByteBuffer source, int type, ByteBuffer filename, ByteBuffer entrypoint, long options, Operation<Long> original) {
        return ReservedWordRetry.compile(options, opts -> original.call(compiler, source, type, filename, entrypoint, opts));
    }
}
//?}
