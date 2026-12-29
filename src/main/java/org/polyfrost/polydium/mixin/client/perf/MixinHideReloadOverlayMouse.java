package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Overlay;
import org.polyfrost.polydium.client.perf.HiddenReloadOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MouseHandler.class)
public abstract class MixinHideReloadOverlayMouse {
    @ModifyExpressionValue(method = {/*? if >= 1.21.11 {*/"onButton"/*?} else {*//*"onPress"*//*?}*/, "onScroll", "handleAccumulatedMovement"}, at = @At(value = "INVOKE", target = /*? if >= 26.2 {*/"Lnet/minecraft/client/gui/Gui;overlay()Lnet/minecraft/client/gui/screens/Overlay;"/*?} else {*//*"Lnet/minecraft/client/Minecraft;getOverlay()Lnet/minecraft/client/gui/screens/Overlay;"*//*?}*/), require = 4)
    private @Nullable Overlay polydium$passHiddenReload(Overlay overlay) {
        return HiddenReloadOverlay.forInput(overlay);
    }
}
