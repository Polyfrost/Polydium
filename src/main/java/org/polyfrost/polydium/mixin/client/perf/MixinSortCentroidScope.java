package org.polyfrost.polydium.mixin.client.perf;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if < 26.2 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if >= 1.21.1 {
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
//?} else {
/^import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.renderer.RenderType;
^///?}
import com.mojang.blaze3d.vertex.VertexSorting;
import org.polyfrost.polydium.client.perf.SortCentroidScope;
import org.spongepowered.asm.mixin.injection.At;
*///?}

@Pseudo
@Mixin(targets = "net.minecraft.client.renderer.MultiBufferSource$BufferSource")
public class MixinSortCentroidScope {
    //? if < 26.2 && >= 1.21.1 {
    /*@WrapOperation(
        method = /^? if >= 1.21.11 {^/"endBatch(Lnet/minecraft/client/renderer/rendertype/RenderType;Lcom/mojang/blaze3d/vertex/BufferBuilder;)V"/^?} else {^//^"endBatch(Lnet/minecraft/client/renderer/RenderType;Lcom/mojang/blaze3d/vertex/BufferBuilder;)V"^//^?}^/,
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/MeshData;sortQuads(Lcom/mojang/blaze3d/vertex/ByteBufferBuilder;Lcom/mojang/blaze3d/vertex/VertexSorting;)Lcom/mojang/blaze3d/vertex/MeshData$SortState;")
    )
    private MeshData.SortState polydium$markDiscarded(MeshData mesh, ByteBufferBuilder buffer, VertexSorting sorting, Operation<MeshData.SortState> original) {
        SortCentroidScope.discarded = true;
        try {
            return original.call(mesh, buffer, sorting);
        } finally {
            SortCentroidScope.discarded = false;
        }
    }
    *///?} else if < 1.21.1 {
    /*@WrapOperation(method = "endBatch(Lnet/minecraft/client/renderer/RenderType;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;end(Lcom/mojang/blaze3d/vertex/BufferBuilder;Lcom/mojang/blaze3d/vertex/VertexSorting;)V"))
    private void polydium$markDiscarded(RenderType type, BufferBuilder builder, VertexSorting sorting, Operation<Void> original) {
        SortCentroidScope.discarded = true;
        try {
            original.call(type, builder, sorting);
        } finally {
            SortCentroidScope.discarded = false;
        }
    }
    *///?}
}
