package org.polyfrost.polydium.mixin.client.compat.popchams;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import org.spongepowered.asm.mixin.injection.Slice;
//?}

@Pseudo
@Mixin(targets = "walksy.popchams.Layers", remap = false)
public abstract class MixinPopChamsWireframe {
    //? if >= 26.3 {
    @ModifyExpressionValue(
            method = "<clinit>",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderPipeline$Builder;withLocation(Ljava/lang/String;)Lcom/mojang/blaze3d/pipeline/RenderPipeline$Builder;", ordinal = 0),
            slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=wireframe_outline")),
            remap = false, require = 0
    )
    private static RenderPipeline.Builder polydium$addColorTarget(RenderPipeline.Builder builder) {
        return builder.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT));
    }
    //?}

    @AllowInjector.OriginalCall(reason = "The game throws when sorting anything but quads, and this render type draws lines")
    @WrapOperation(
            method = "<clinit>",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderSetup$RenderSetupBuilder;sortOnUpload()Lnet/minecraft/client/renderer/rendertype/RenderSetup$RenderSetupBuilder;", ordinal = 1),
            remap = false, require = 0
    )
    private static RenderSetup.RenderSetupBuilder polydium$dontSortLines(RenderSetup.RenderSetupBuilder builder, Operation<RenderSetup.RenderSetupBuilder> original) {
        return builder;
    }
}
//?}
