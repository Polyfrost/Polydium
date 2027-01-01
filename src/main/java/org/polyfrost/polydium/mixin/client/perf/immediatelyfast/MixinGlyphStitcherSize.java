package org.polyfrost.polydium.mixin.client.perf.immediatelyfast;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if >= 1.21.10 {
import com.mojang.blaze3d.font.GlyphBitmap;
import com.mojang.blaze3d.font.GlyphInfo;
//?} else
//import com.mojang.blaze3d.font.SheetGlyphInfo;
//? if >= 1.21.10 {
import net.minecraft.client.gui.font.GlyphStitcher;
//?} else
//import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.FontTexture;
import net.minecraft.client.gui.font.GlyphRenderTypes;
//? if >= 26.4 {
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
//?}
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.client.perf.FontAtlasSize;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;
//? if >= 1.21.10 && < 26.4
//import java.util.function.Supplier;

//? if >= 1.21.10 {
@Mixin(GlyphStitcher.class)
//?} else
//@Mixin(FontSet.class)
public abstract class MixinGlyphStitcherSize implements FontAtlasSize.Holder {
    @Shadow
    @Final
    private List<FontTexture> textures;

    @Unique
    private @Nullable FontAtlasSize polydium$atlasSize;

    @Override
    public void polydium$setAtlasSize(FontAtlasSize size) {
        this.polydium$atlasSize = size;
    }

    //? if >= 26.4 {
    @WrapOperation(method = "stitch", at = @At(value = "NEW", target = "(Lnet/minecraft/client/renderer/texture/TextureManager;Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/gui/font/GlyphRenderTypes;Z)Lnet/minecraft/client/gui/font/FontTexture;"))
    private FontTexture polydium$limitSize(TextureManager textureManager, Identifier textureId, GlyphRenderTypes renderTypes, boolean colored, Operation<FontTexture> original, GlyphInfo info, GlyphBitmap glyph) {
    //?} else if >= 1.21.10 {
    /*@WrapOperation(method = "stitch", at = @At(value = "NEW", target = "(Ljava/util/function/Supplier;Lnet/minecraft/client/gui/font/GlyphRenderTypes;Z)Lnet/minecraft/client/gui/font/FontTexture;"))
    private FontTexture polydium$limitSize(Supplier<String> label, GlyphRenderTypes renderTypes, boolean colored, Operation<FontTexture> original, GlyphInfo info, GlyphBitmap glyph) {
    *///?} else {
    /*@WrapOperation(method = "stitch", at = @At(value = "NEW", target = "(Lnet/minecraft/client/gui/font/GlyphRenderTypes;Z)Lnet/minecraft/client/gui/font/FontTexture;"))
    private FontTexture polydium$limitSize(GlyphRenderTypes renderTypes, boolean colored, Operation<FontTexture> original, SheetGlyphInfo glyph) {
    *///?}
        if (this.polydium$atlasSize != null) FontAtlasSize.limit = this.polydium$atlasSize.limitFor(this.textures.size(), colored, glyph.getPixelWidth(), glyph.getPixelHeight());
        try {
            //? if >= 26.4 {
            return original.call(textureManager, textureId, renderTypes, colored);
            //?} else if >= 1.21.10 {
            /*return original.call(label, renderTypes, colored);
            *///?} else
            //return original.call(renderTypes, colored);
        } finally {
            FontAtlasSize.limit = FontAtlasSize.UNLIMITED;
        }
    }
}
