package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 && < 26.3 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import org.joml.Matrix4f;
import org.polyfrost.polydium.client.perf.GuiItemGlint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TextureTransform.class)
public class MixinGuiItemGlintCaptureTransform {
    // Captured glint UVs leave out the scroll, which the overlay adds back each frame
    @ModifyReturnValue(method = "setupGlintTexturing", at = @At("RETURN"))
    private static Matrix4f polydium$withoutScroll(Matrix4f matrix) {
        return GuiItemGlint.capture != null ? matrix.m30(0.0F).m31(0.0F) : matrix;
    }
}
*///?}
