package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReceiver;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Overlay;
import org.polyfrost.polydium.client.perf.HiddenReloadOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Gui.class)
public abstract class MixinHideReloadOverlayGui {
    @ModifyExpressionValue(method = {"isPausing", "handleKeybinds"}, at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/Gui;overlay:Lnet/minecraft/client/gui/screens/Overlay;"), require = 3)
    private @Nullable Overlay polydium$passHiddenReload(Overlay overlay) {
        return HiddenReloadOverlay.forInput(overlay);
    }

    @ModifyReceiver(method = "extractRenderState", at = @At(value = "INVOKE", target = /*? if >= 26.4 {*/"Lnet/minecraft/client/gui/screens/Overlay;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"/*?} else {*//*"Lnet/minecraft/client/gui/screens/Overlay;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"*//*?}*/), require = 1)
    private Overlay polydium$beforeOverlayDraw(Overlay overlay, GuiGraphicsExtractor graphics/*? if < 26.4 {*//*, int mouseX, int mouseY, float partialTick*//*?}*/) {
        return HiddenReloadOverlay.beforeDraw(overlay);
    }
}
//?}
