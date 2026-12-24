package org.polyfrost.polydium.mixin.client.perf.immediatelyfast;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.font.FontTexture;
import org.polyfrost.polydium.client.perf.FontAtlasSize;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FontTexture.class)
public abstract class MixinFontTextureSize {
    @Unique
    private final int polydium$limit = FontAtlasSize.limit;

    @ModifyExpressionValue(method = "<init>", at = @At(value = "CONSTANT", args = "intValue=256"))
    private int polydium$limitSize(int size) {
        return Math.min(size, FontAtlasSize.limit);
    }

    @ModifyExpressionValue(method = "add", at = @At(value = "CONSTANT", args = "floatValue=256.0"))
    private float polydium$limitUvSize(float size) {
        return Math.min(size, this.polydium$limit);
    }

    //? if < 1.21.10 {
    /*@ModifyExpressionValue(method = "dumpContents", at = @At(value = "CONSTANT", args = "intValue=256"))
    private int polydium$limitDumpSize(int size) {
        return Math.min(size, this.polydium$limit);
    }
    *///?}
}
