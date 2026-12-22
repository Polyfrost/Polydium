package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.10 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Font;
//? if >= 26.2
import net.minecraft.client.renderer.feature.TextFeatureRenderer;
import org.polyfrost.polydium.client.perf.WorldTextBlocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Applied before the default priority so that mods which replace the whole visit stay outside this one
//? if >= 26.2 {
@Mixin(value = TextFeatureRenderer.class, priority = 900)
//?} else {
/*@Mixin(value = Font.class, priority = 900)
*///?}
public abstract class MixinWorldText {
    @WrapOperation(
            //? if >= 26.3 {
            method = "renderText",
            //?} else if >= 26.2 {
            /*method = "buildGroup",
            *///?} else if >= 26.1 {
            /*method = {
                    "drawInBatch(Ljava/lang/String;FFIZLorg/joml/Matrix4fc;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V",
                    "drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4fc;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V",
                    "drawInBatch(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4fc;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V"
            },
            *///?} else {
            /*method = {
                    "drawInBatch(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V",
                    "drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V",
                    "drawInBatch(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V"
            },
            *///?}
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font$PreparedText;visit(Lnet/minecraft/client/gui/Font$GlyphVisitor;)V")
    )
    private /*? if >= 26.3 {*/static /*?}*/void polydium$drawTextBlocks(Font.PreparedText text, Font.GlyphVisitor visitor, Operation<Void> original) {
        if (!WorldTextBlocks.draw(text, visitor)) {
            original.call(text, visitor);
        }
    }
}
//?}
