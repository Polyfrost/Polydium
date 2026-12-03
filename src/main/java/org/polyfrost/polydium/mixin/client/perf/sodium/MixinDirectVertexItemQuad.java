package org.polyfrost.polydium.mixin.client.perf.sodium;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalLongRef;
//? if >= 1.21.1 {
import com.mojang.renderpearl.api.vertex.VertexFormat;
//?} else
/*import net.caffeinemc.mods.sodium.api.vertex.format.VertexFormatDescription;*/
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import net.caffeinemc.mods.sodium.api.vertex.format.common.EntityVertex;
import org.lwjgl.system.MemoryStack;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.DirectVertexBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.immediate.model.BakedModelEncoder", remap = false)
public abstract class MixinDirectVertexItemQuad {
    @WrapOperation(method = /*? if >= 26.1 || < 1.21.1 {*/"writeQuadVertices"/*?} else {*//*{"writeQuadVertices(Lnet/caffeinemc/mods/sodium/api/vertex/buffer/VertexBufferWriter;Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/caffeinemc/mods/sodium/client/model/quad/ModelQuadView;IIIZ)V", /^? if >= 1.21.11 {^/"writeQuadVertices(Lnet/caffeinemc/mods/sodium/api/vertex/buffer/VertexBufferWriter;Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/caffeinemc/mods/sodium/client/model/quad/ModelQuadView;FFFF[F[II)V"/^?} else {^//^"writeQuadVertices(Lnet/caffeinemc/mods/sodium/api/vertex/buffer/VertexBufferWriter;Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/caffeinemc/mods/sodium/client/model/quad/ModelQuadView;FFFF[FZ[II)V"^//^?}^/}*//*?}*/, at = @At(value = "INVOKE", target = "Lorg/lwjgl/system/MemoryStack;stackPush()Lorg/lwjgl/system/MemoryStack;"))
    private static MemoryStack polydium$skipStack(Operation<MemoryStack> original,
                                                  @Local(argsOnly = true) VertexBufferWriter writer,
                                                  @Share("polydium$direct") LocalLongRef direct) {
        long pointer = DirectVertexBuffers.reserve(writer, EntityVertex.FORMAT, EntityVertex.STRIDE, 4);
        direct.set(pointer);
        return pointer != 0L && PolydiumToggles.skipItemQuadStack ? null : original.call();
    }

    @WrapOperation(method = /*? if >= 26.1 || < 1.21.1 {*/"writeQuadVertices"/*?} else {*//*{"writeQuadVertices(Lnet/caffeinemc/mods/sodium/api/vertex/buffer/VertexBufferWriter;Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/caffeinemc/mods/sodium/client/model/quad/ModelQuadView;IIIZ)V", /^? if >= 1.21.11 {^/"writeQuadVertices(Lnet/caffeinemc/mods/sodium/api/vertex/buffer/VertexBufferWriter;Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/caffeinemc/mods/sodium/client/model/quad/ModelQuadView;FFFF[F[II)V"/^?} else {^//^"writeQuadVertices(Lnet/caffeinemc/mods/sodium/api/vertex/buffer/VertexBufferWriter;Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/caffeinemc/mods/sodium/client/model/quad/ModelQuadView;FFFF[FZ[II)V"^//^?}^/}*//*?}*/, at = @At(value = "INVOKE", target = "Lorg/lwjgl/system/MemoryStack;nmalloc(I)J"))
    private static long polydium$writeIntoTarget(MemoryStack stack, int size, Operation<Long> original,
                                                 @Share("polydium$direct") LocalLongRef direct) {
        return direct.get() != 0L ? direct.get() : original.call(stack, size);
    }

    @WrapOperation(
            method = /*? if >= 26.1 || < 1.21.1 {*/"writeQuadVertices"/*?} else {*//*{"writeQuadVertices(Lnet/caffeinemc/mods/sodium/api/vertex/buffer/VertexBufferWriter;Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/caffeinemc/mods/sodium/client/model/quad/ModelQuadView;IIIZ)V", /^? if >= 1.21.11 {^/"writeQuadVertices(Lnet/caffeinemc/mods/sodium/api/vertex/buffer/VertexBufferWriter;Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/caffeinemc/mods/sodium/client/model/quad/ModelQuadView;FFFF[F[II)V"/^?} else {^//^"writeQuadVertices(Lnet/caffeinemc/mods/sodium/api/vertex/buffer/VertexBufferWriter;Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/caffeinemc/mods/sodium/client/model/quad/ModelQuadView;FFFF[FZ[II)V"^//^?}^/}*//*?}*/,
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
                                          @Share("polydium$direct") LocalLongRef direct) {
        if (direct.get() == 0L) {
            original.call(writer, stack, source, count, format);
        }
    }
}
