package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.gui.screens.Overlay;
import org.polyfrost.polydium.client.perf.HiddenReloadOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(KeyboardHandler.class)
public abstract class MixinHideReloadOverlayKeyboard {
    //? if >= 26.3 {
    @ModifyExpressionValue(method = {"charTyped", "textEditing"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;overlay()Lnet/minecraft/client/gui/screens/Overlay;"), require = 2)
    //?} else if >= 26.2 {
    /*@ModifyExpressionValue(method = {"charTyped", "preeditCallback"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;overlay()Lnet/minecraft/client/gui/screens/Overlay;"), require = 2)
    *///?} else if >= 26.1 {
    /*@ModifyExpressionValue(method = {"charTyped", "preeditCallback"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getOverlay()Lnet/minecraft/client/gui/screens/Overlay;"), require = 2)
    *///?} else {
    /*@ModifyExpressionValue(method = "charTyped", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getOverlay()Lnet/minecraft/client/gui/screens/Overlay;"), require = 1)
    *///?}
    private @Nullable Overlay polydium$passHiddenReload(Overlay overlay) {
        return HiddenReloadOverlay.forInput(overlay);
    }
}
