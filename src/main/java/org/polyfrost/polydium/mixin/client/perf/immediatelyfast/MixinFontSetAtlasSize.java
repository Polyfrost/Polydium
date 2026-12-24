package org.polyfrost.polydium.mixin.client.perf.immediatelyfast;

import com.mojang.blaze3d.font.GlyphProvider;
//? if >= 1.21.10 {
import com.mojang.blaze3d.font.GlyphBitmap;
import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.UnbakedGlyph;
import net.minecraft.client.gui.font.GlyphStitcher;
//?} else
//import com.mojang.blaze3d.font.GlyphInfo;
import it.unimi.dsi.fastutil.ints.IntIterator;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.client.gui.font.FontOption;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import org.polyfrost.polydium.client.perf.FontAtlasSize;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Set;

@Mixin(FontSet.class)
public abstract class MixinFontSetAtlasSize {
    @Shadow
    private List<GlyphProvider.Conditional> allProviders;

    @Shadow
    private BakedGlyph missingGlyph;

    //? if >= 1.21.10 {
    @Shadow
    @Final
    private GlyphStitcher stitcher;
    //?}

    @Inject(method = "reload(Ljava/util/Set;)V", at = @At("HEAD"))
    private void polydium$chooseAtlasSize(Set<FontOption> options, CallbackInfo ci) {
        //? if >= 1.21.10 {
        Object holder = this.stitcher;
        //?} else
        //Object holder = this;
        ((FontAtlasSize.Holder) holder).polydium$setAtlasSize(this.polydium$measure(options));
    }

    @Unique
    private FontAtlasSize polydium$measure(Set<FontOption> options) {
        FontAtlasSize atlas = new FontAtlasSize();
        BakedGlyph unused = this.missingGlyph;
        //? if >= 1.21.10 {
        UnbakedGlyph.Stitcher measure = new UnbakedGlyph.Stitcher() {
            @Override
            public BakedGlyph stitch(GlyphInfo info, GlyphBitmap glyph) {
                atlas.add(glyph.getPixelWidth(), glyph.getPixelHeight(), glyph.isColored());
                return unused;
            }

            @Override
            public BakedGlyph getMissing() {
                return unused;
            }
        };
        //?}
        IntSet seen = new IntOpenHashSet();
        for (GlyphProvider.Conditional conditional : this.allProviders) {
            if (!conditional.filter().apply(options)) continue;
            GlyphProvider provider = conditional.provider();
            for (IntIterator codepoints = provider.getSupportedGlyphs().iterator(); codepoints.hasNext(); ) {
                int codepoint = codepoints.nextInt();
                if (!seen.add(codepoint)) continue;
                //? if >= 1.21.10 {
                UnbakedGlyph glyph = provider.getGlyph(codepoint);
                if (glyph != null) glyph.bake(measure);
                //?} else {
                /*GlyphInfo glyph = provider.getGlyph(codepoint);
                if (glyph != null) glyph.bake(sheet -> {
                    atlas.add(sheet.getPixelWidth(), sheet.getPixelHeight(), sheet.isColored());
                    return unused;
                });
                *///?}
                if (atlas.tooBig()) return atlas;
            }
        }
        return atlas;
    }
}
