package org.polyfrost.polydium.mixin.client.perf.opengl;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
//? if >= 26.3
import com.mojang.renderpearl.backend.opengl.GlStateManager;
//? if >= 1.21.11 && < 26.3
/*import com.mojang.blaze3d.opengl.GlStateManager;*/
//? if < 1.21.11
/*import com.mojang.blaze3d.platform.GlStateManager;*/
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GlStateManager.class)
public abstract class MixinGlTextureUnitCount {
    @Unique
    private static final int polydium$MIN_COMBINED_TEXTURE_UNITS = 48;

    //? if >= 26.4 {
    @ModifyExpressionValue(method = "<init>", at = @At(value = "CONSTANT", args = "intValue=12"))
    private int polydium$textureUnits(int units) {
        return Math.max(units, polydium$MIN_COMBINED_TEXTURE_UNITS);
    }
    //?} else {
    /*@ModifyExpressionValue(method = "<clinit>", at = @At(value = "CONSTANT", args = "intValue=12"))
    private static int polydium$textureUnits(int units) {
        return Math.max(units, polydium$MIN_COMBINED_TEXTURE_UNITS);
    }
    *///?}
}
