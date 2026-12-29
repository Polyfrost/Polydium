package org.polyfrost.polydium.mixin.client.fix;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.font.GlyphInfo;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.network.chat.Style;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

// fixes MC-302569
@Mixin(Font.class)
public abstract class MixinFontObfuscatedShaking {
    @ModifyExpressionValue(
            method = "getGlyph",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GlyphSource;getRandomGlyph(Lnet/minecraft/util/RandomSource;I)Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;"
            )
    )
    private BakedGlyph polydium$fixObfuscatedGlyph(BakedGlyph original, @Local(ordinal = 0) BakedGlyph glyph) {
        return new polydium$CustomBakedGlyph(original, glyph.info());
    }

    @Unique
    private record polydium$CustomBakedGlyph(BakedGlyph glyph, GlyphInfo info) implements BakedGlyph {
        @Override
        public TextRenderable.@Nullable Styled createGlyph(float x, float y, int color, int shadowColor, Style style, float boldOffset, float shadowOffset) {
            return this.glyph.createGlyph(x, y, color, shadowColor, style, boldOffset, shadowOffset);
        }
    }
}
//?}
