package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Overlay;
import org.polyfrost.polydium.client.perf.HiddenReloadOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if < 26.2 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
*///?}

@Mixin(Minecraft.class)
public abstract class MixinHideReloadOverlayKeybinds {
    //? if >= 26.2 {
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;overlay()Lnet/minecraft/client/gui/screens/Overlay;"), require = 1)
    private @Nullable Overlay polydium$passHiddenReload(Overlay overlay) {
        return HiddenReloadOverlay.forInput(overlay);
    }
    //?} else {
    /*@ModifyExpressionValue(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;overlay:Lnet/minecraft/client/gui/screens/Overlay;", ordinal = /^? if >= 1.21.11 {^/2/^?} else {^//^0^//^?}^/), require = 1)
    private @Nullable Overlay polydium$passHiddenReload(Overlay overlay) {
        return HiddenReloadOverlay.forInput(overlay);
    }

    @ModifyExpressionValue(method = "handleKeybinds", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;overlay:Lnet/minecraft/client/gui/screens/Overlay;"), require = 1)
    private @Nullable Overlay polydium$passHiddenReloadCommandKey(Overlay overlay) {
        return HiddenReloadOverlay.forInput(overlay);
    }

    @WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Overlay;isPauseScreen()Z"), require = 1)
    private boolean polydium$hiddenReloadDoesNotPause(Overlay overlay, Operation<Boolean> original) {
        return HiddenReloadOverlay.forInput(overlay) != null && original.call(overlay);
    }
    *///?}
}
