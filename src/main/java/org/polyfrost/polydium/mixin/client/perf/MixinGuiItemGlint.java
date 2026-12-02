package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.8 {
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.render.GuiRenderer;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
//?} else {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.render.state.BlitRenderState;
import net.minecraft.client.gui.render.state.GuiItemRenderState;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import org.polyfrost.polydium.client.perf.GuiItemBake;
*///?}
import org.polyfrost.polydium.client.perf.GuiItemGlint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(GuiRenderer.class)
public class MixinGuiItemGlint {
    //? if >= 26.1 {
    @ModifyArg(method = "submitBlitFromItemAtlas", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/state/gui/GuiRenderState;addBlitToCurrentLayer(Lnet/minecraft/client/renderer/state/gui/BlitRenderState;)V"))
    //?} else
    //@ModifyArg(method = "submitBlitFromItemAtlas", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/state/GuiRenderState;submitBlitToCurrentLayer(Lnet/minecraft/client/gui/render/state/BlitRenderState;)V"))
    private BlitRenderState polydium$queueGlint(BlitRenderState blit, @Local(argsOnly = true) GuiItemRenderState item) {
        GuiItemGlint.queue(item.itemStackRenderState(), blit);
        return blit;
    }

    //? if < 26.1 {
    /*@WrapMethod(method = "renderItemToAtlas")
    private void polydium$drawWithoutFoil(TrackingItemStackRenderState item, PoseStack poseStack, int x, int y, int size, Operation<Void> original) {
        GuiItemGlint.withoutFoil = GuiItemBake.glintOverlay(item);
        try {
            original.call(item, poseStack, x, y, size);
        } finally {
            GuiItemGlint.withoutFoil = false;
        }
    }
    *///?}
}
//?}
