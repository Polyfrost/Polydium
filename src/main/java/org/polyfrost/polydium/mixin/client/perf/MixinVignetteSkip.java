//~ identifier
package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if < 26.4
//import com.mojang.blaze3d.pipeline.RenderPipeline;
//? if < 26.2
//import net.minecraft.client.gui.Gui;
//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else
//import net.minecraft.client.gui.GuiGraphics;
//? if >= 26.4
import net.minecraft.client.gui.GuiPipeline;
//? if >= 26.2
import net.minecraft.client.gui.Hud;
//? if < 26.4
//import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.polyfrost.polydium.client.perf.VignetteSkip;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Leaves out the fullscreen vignette quad while it is exactly black and so changes nothing (see VignetteSkip): from about
 * 28 seconds after stepping into full light. Only the quad itself is wrapped, so vanilla still works out the brightness
 * and the world border warning every time, and mods that cancel or replace the vignette keep working.
 *
 * Not on 1.21.1: its vignette is drawn at once with a float shader color instead of a vertex color.
 */
//? if >= 26.2 {
@Mixin(Hud.class)
//?} else
//@Mixin(Gui.class)
@SuppressWarnings("ReferenceEquality") // identity comparison on purpose
public abstract class MixinVignetteSkip {
    //? if >= 26.4 {
    @WrapOperation(method = "extractVignette", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIII)V"), require = 0)
    private void polydium$skipInvisibleVignette(GuiGraphicsExtractor graphics, GuiPipeline pipeline, Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight, int color, Operation<Void> original) {
    //?} else if >= 26.1 {
    /*@WrapOperation(method = "extractVignette", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIII)V"), require = 0)
    private void polydium$skipInvisibleVignette(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight, int color, Operation<Void> original) {
    *///?} else {
    /*@WrapOperation(method = "renderVignette", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIII)V"), require = 0)
    private void polydium$skipInvisibleVignette(GuiGraphics graphics, RenderPipeline pipeline, Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight, int color, Operation<Void> original) {
    *///?}
        if (pipeline == /*? if >= 26.4 {*/GuiPipeline/*?} else {*//*RenderPipelines*//*?}*/.VIGNETTE && VignetteSkip.skip(color))
            return;
        original.call(graphics, pipeline, texture, x, y, u, v, width, height, textureWidth, textureHeight, color);
    }
}
//?}
