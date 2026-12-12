package org.polyfrost.polydium.mixin.client.compat.cwb;

//? if >= 26.2 {
import net.minecraft.client.gui.Gui;
//?} else
/*import net.minecraft.client.Minecraft;*/
import net.minecraft.client.gui.screens.Overlay;
import org.polyfrost.polydium.compat.CwbFullscreenSync;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >= 26.2 {
@Mixin(Gui.class)
//?} else
/*@Mixin(Minecraft.class)*/
public abstract class MixinCwbOverlayClosed {
    @Inject(method = "setOverlay", at = @At("RETURN"))
    private void polydium$cwbOverlayClosed(Overlay overlay, CallbackInfo ci) {
        if (overlay == null) CwbFullscreenSync.onOverlayClosed();
    }
}
