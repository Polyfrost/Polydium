//~ identifier
package org.polyfrost.polydium.mixin.client.perf;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
//? if >= 1.21.11 && < 26.4
//import com.mojang.blaze3d.pipeline.RenderPipeline;
//? if < 1.21.11
//import com.mojang.blaze3d.systems.RenderSystem;
//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}
//? if >= 26.4
import net.minecraft.client.gui.GuiPipeline;
//? if >= 26.2 {
import net.minecraft.client.gui.Hud;
//?} else {
/*import net.minecraft.client.gui.Gui;
*///?}
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The vignette multiplies the screen by one minus its color, so a black one leaves every pixel as it was.
 */
@Mixin(/*? if >= 26.2 {*/Hud.class/*?} else {*//*Gui.class*//*?}*/)
public abstract class MixinVignetteSkip {
    //? if >= 26.4 {
    @WrapWithCondition(method = "extractVignette", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIII)V"))
    private boolean polydium$skipBlackVignette(GuiGraphicsExtractor graphics, GuiPipeline pipeline, Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight, int color) {
        return (color & 0xFFFFFF) != 0;
    }
    //?} else if >= 26.1 {
    /*@WrapWithCondition(method = "extractVignette", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIII)V"))
    private boolean polydium$skipBlackVignette(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight, int color) {
        return (color & 0xFFFFFF) != 0;
    }
    *///?} else if >= 1.21.11 {
    /*@WrapWithCondition(method = "renderVignette", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIII)V"))
    private boolean polydium$skipBlackVignette(GuiGraphics graphics, RenderPipeline pipeline, Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight, int color) {
        return (color & 0xFFFFFF) != 0;
    }
    *///?} else {
    /*@WrapWithCondition(method = "renderVignette", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/Identifier;IIIFFIIII)V"))
    private boolean polydium$skipBlackVignette(GuiGraphics graphics, Identifier texture, int x, int y, int z, float u, float v, int width, int height, int textureWidth, int textureHeight) {
        // The color fades towards black without reaching it. Below half an 8-bit step it no longer changes a pixel
        float[] color = RenderSystem.getShaderColor();
        return Math.max(color[0], Math.max(color[1], color[2])) >= 0.5F / 255.0F;
    }
    *///?}
}
