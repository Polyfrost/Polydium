package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 && < 26.3 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import org.joml.Matrix4f;
import org.polyfrost.polydium.client.perf.GuiItemGlint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RenderType.class)
public abstract class MixinGuiItemGlintCaptureTransform {
    @Shadow
    public abstract RenderPipeline pipeline();

    //? if >= 26.2 {
    @WrapOperation(method = "writeDynamicTransforms", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/TextureTransform;createMatrix()Lorg/joml/Matrix4f;"))
    //?} else
    //@WrapOperation(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/TextureTransform;getMatrix()Lorg/joml/Matrix4f;"))
    private Matrix4f polydium$captureScroll(TextureTransform transform, Operation<Matrix4f> original) {
        Matrix4f matrix = original.call(transform);
        return GuiItemGlint.capture != null ? GuiItemGlint.captureMatrix(transform, this.pipeline(), matrix) : matrix;
    }
}
*///?}
