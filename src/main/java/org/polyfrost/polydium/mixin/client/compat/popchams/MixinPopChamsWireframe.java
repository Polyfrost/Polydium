package org.polyfrost.polydium.mixin.client.compat.popchams;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

@Pseudo
@Mixin(targets = "walksy.popchams.Layers", remap = false)
public abstract class MixinPopChamsWireframe {
    @ModifyExpressionValue(
            method = "<clinit>",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderPipeline$Builder;withLocation(Ljava/lang/String;)Lcom/mojang/blaze3d/pipeline/RenderPipeline$Builder;", ordinal = 0),
            slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=wireframe_outline")),
            remap = false, require = 0
    )
    private static RenderPipeline.Builder polydium$addColorTarget(RenderPipeline.Builder builder) {
        return builder.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT));
    }
}
//?}
