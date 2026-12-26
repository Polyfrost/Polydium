package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

//? if >= 26.1 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
//? if < 26.2 {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.item.ItemStackRenderState;
*///?}
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@SuppressWarnings("ReferenceEquality") // identity comparison on purpose
@Mixin(ItemFeatureRenderer.class)
public abstract class MixinItemVertexBuilderReuse {
    @Unique
    private /*? if >= 26.2 {*/ItemFeatureRenderer.@Nullable Submit/*?} else {*//*SubmitNodeStorage.@Nullable ItemSubmit*//*?}*/ polydium$lastSubmit;
    @Unique
    private @Nullable RenderType polydium$lastRenderType;
    @Unique
    private @Nullable VertexConsumer polydium$lastVertexBuilder;

    //? if >= 26.2 {
    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @WrapOperation(
            method = "prepareMainSubmit",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/ItemFeatureRenderer;getVertexBuilder(Lnet/minecraft/client/renderer/rendertype/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;")
    )
    private VertexConsumer polydium$inline$reuseVertexBuilder(ItemFeatureRenderer renderer, RenderType renderType, Operation<VertexConsumer> original,
            ItemFeatureRenderer.Submit submit) {
        VertexConsumer last = this.polydium$lastVertexBuilder;
        if (last != null && submit == this.polydium$lastSubmit && renderType == this.polydium$lastRenderType && renderType.canConsolidateConsecutiveGeometry()) {
            return last;
        }
        VertexConsumer builder = original.call(renderer, renderType);
        this.polydium$lastSubmit = submit;
        this.polydium$lastRenderType = renderType;
        this.polydium$lastVertexBuilder = builder;
        return builder;
    }
    //?} else {
    /*@WrapOperation(
            method = "renderItem",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;getBuffer(Lnet/minecraft/client/renderer/rendertype/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;")
    )
    private VertexConsumer polydium$inline$reuseVertexBuilder(MultiBufferSource.BufferSource bufferSource, RenderType renderType, Operation<VertexConsumer> original,
                                                       MultiBufferSource.BufferSource itemBufferSource, OutlineBufferSource outlineBufferSource, SubmitNodeStorage.ItemSubmit submit) {
        boolean plain = submit.foilType() == ItemStackRenderState.FoilType.NONE;
        VertexConsumer last = this.polydium$lastVertexBuilder;
        if (last != null && plain && submit == this.polydium$lastSubmit && renderType == this.polydium$lastRenderType && renderType.canConsolidateConsecutiveGeometry()) {
            return last;
        }
        VertexConsumer builder = original.call(bufferSource, renderType);
        if (plain) {
            this.polydium$lastSubmit = submit;
            this.polydium$lastRenderType = renderType;
            this.polydium$lastVertexBuilder = builder;
        }
        return builder;
    }
    *///?}

    @Inject(method = /*? if >= 26.2 {*/"buildGroup"/*?} else {*//*"renderItem"*//*?}*/, at = {@At("HEAD"), @At("RETURN")})
    private void polydium$forgetVertexBuilder(CallbackInfo ci) {
        this.polydium$lastSubmit = null;
        this.polydium$lastRenderType = null;
        this.polydium$lastVertexBuilder = null;
    }
}
//?}
