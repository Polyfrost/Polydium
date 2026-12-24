package org.polyfrost.polydium.mixin.client.perf.immediatelyfast;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
//? if >= 1.21.10 {
import com.mojang.blaze3d.font.GlyphBitmap;
import net.minecraft.client.gui.font.GlyphStitcher;
//?} else {
/*import com.mojang.blaze3d.font.SheetGlyphInfo;
import net.minecraft.client.gui.font.FontSet;
*///?}
import net.minecraft.client.gui.font.FontTexture;
import net.minecraft.client.gui.font.GlyphRenderTypes;
//? if >= 26.4 {
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
//?}
import org.polyfrost.polydium.client.perf.FontAtlasSize;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;
//? if >= 1.21.10 && < 26.4
//import java.util.function.Supplier;

//? if >= 1.21.10 {
@Mixin(GlyphStitcher.class)
//?} else
//@Mixin(FontSet.class)
public abstract class MixinGlyphStitcherSize {
    @Shadow
    @Final
    private List<FontTexture> textures;

    //? if >= 26.4 {
    @WrapOperation(method = "stitch", at = @At(value = "NEW", target = "(Lnet/minecraft/client/renderer/texture/TextureManager;Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/gui/font/GlyphRenderTypes;Z)Lnet/minecraft/client/gui/font/FontTexture;"))
    private FontTexture polydium$limitSize(TextureManager textureManager, Identifier textureId, GlyphRenderTypes renderTypes, boolean colored, Operation<FontTexture> original, @Local(argsOnly = true) GlyphBitmap glyph) {
    //?} else if >= 1.21.10 {
    /*@WrapOperation(method = "stitch", at = @At(value = "NEW", target = "(Ljava/util/function/Supplier;Lnet/minecraft/client/gui/font/GlyphRenderTypes;Z)Lnet/minecraft/client/gui/font/FontTexture;"))
    private FontTexture polydium$limitSize(Supplier<String> label, GlyphRenderTypes renderTypes, boolean colored, Operation<FontTexture> original, @Local(argsOnly = true) GlyphBitmap glyph) {
    *///?} else {
    /*@WrapOperation(method = "stitch", at = @At(value = "NEW", target = "(Lnet/minecraft/client/gui/font/GlyphRenderTypes;Z)Lnet/minecraft/client/gui/font/FontTexture;"))
    private FontTexture polydium$limitSize(GlyphRenderTypes renderTypes, boolean colored, Operation<FontTexture> original, @Local(argsOnly = true) SheetGlyphInfo glyph) {
    *///?}
        FontAtlasSize.limit = FontAtlasSize.limitFor(this.textures.size(), glyph.getPixelWidth(), glyph.getPixelHeight());
        try {
            //? if >= 26.4 {
            return original.call(textureManager, textureId, renderTypes, colored);
            //?} else if >= 1.21.10 {
            /*return original.call(label, renderTypes, colored);
            *///?} else
            //return original.call(renderTypes, colored);
        } finally {
            FontAtlasSize.limit = Integer.MAX_VALUE;
        }
    }
}
