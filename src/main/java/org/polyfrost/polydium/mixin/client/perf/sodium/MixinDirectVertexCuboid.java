package org.polyfrost.polydium.mixin.client.perf.sodium;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
//? if >= 1.21.1 {
import com.mojang.renderpearl.api.vertex.VertexFormat;
//?} else
/*import net.caffeinemc.mods.sodium.api.vertex.format.VertexFormatDescription;*/
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import net.caffeinemc.mods.sodium.api.vertex.format.common.EntityVertex;
import net.caffeinemc.mods.sodium.client.render.immediate.model.ModelCuboid;
import org.lwjgl.system.MemoryStack;
import org.polyfrost.polydium.client.perf.DirectVertexBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.immediate.model.EntityRenderer", remap = false)
public abstract class MixinDirectVertexCuboid {
    @WrapOperation(method = "renderCuboid", at = @At(value = "INVOKE", target = "Lorg/lwjgl/system/MemoryStack;nmalloc(II)J"))
    private static long polydium$writeIntoTarget(MemoryStack stack, int alignment, int size, Operation<Long> original,
                                                 @Local(argsOnly = true) VertexBufferWriter writer,
                                                 @Local(argsOnly = true) ModelCuboid cuboid,
                                                 @Share("polydium$direct") LocalBooleanRef direct) {
        int faces = 0;
        for (int face = 0; face < /*? if >= 1.21.8 || (>= 1.21.1 && < 1.21.4) {*/ModelCuboid.NUM_CUBE_FACES/*?} else {*//*6*//*?}*/; face++) {
            if (cuboid.shouldDrawFace(face)) {
                faces++;
            }
        }
        if (faces > 0) {
            long pointer = DirectVertexBuffers.reserve(writer, EntityVertex.FORMAT, EntityVertex.STRIDE, faces * /*? if >= 1.21.8 || (>= 1.21.1 && < 1.21.4) {*/ModelCuboid.NUM_FACE_VERTICES/*?} else {*//*4*//*?}*/);
            if (pointer != 0L) {
                direct.set(true);
                return pointer;
            }
        }
        return original.call(stack, alignment, size);
    }

    @WrapOperation(
            method = "renderCuboid",
            //? if >= 1.21.1 {
            at = {
                    @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/api/vertex/buffer/VertexBufferWriter;push(Lorg/lwjgl/system/MemoryStack;JILcom/mojang/renderpearl/api/vertex/VertexFormat;)V"),
                    // Sodium 0.9.3-beta.2 and above
                    @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/api/vertex/buffer/VertexBufferWriter;sodium$push(Lorg/lwjgl/system/MemoryStack;JILcom/mojang/renderpearl/api/vertex/VertexFormat;)V")
            }
    )
    private static void polydium$skipCopy(VertexBufferWriter writer, MemoryStack stack, long source, int count, VertexFormat format, Operation<Void> original,
    //?} else {
            /*at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/api/vertex/buffer/VertexBufferWriter;push(Lorg/lwjgl/system/MemoryStack;JILnet/caffeinemc/mods/sodium/api/vertex/format/VertexFormatDescription;)V")
    )
    private static void polydium$skipCopy(VertexBufferWriter writer, MemoryStack stack, long source, int count, VertexFormatDescription format, Operation<Void> original,
    *///?}
                                          @Share("polydium$direct") LocalBooleanRef direct) {
        if (!direct.get()) {
            original.call(writer, stack, source, count, format);
        }
    }
}
