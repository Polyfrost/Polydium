package org.polyfrost.polydium.mixin.client.perf;

//? if < 26.2 {
/*import com.llamalad7.mixinextras.injector.ModifyReceiver;
//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/^import net.minecraft.client.gui.GuiGraphics;
^///?}
import net.minecraft.client.gui.screens.Overlay;
import net.minecraft.client.renderer.GameRenderer;
import org.polyfrost.polydium.client.perf.HiddenReloadOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
public abstract class MixinHideReloadOverlayRenderer {
    //? if >= 26.1 {
    @ModifyReceiver(method = "extractGui", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Overlay;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"), require = 1)
    private Overlay polydium$beforeOverlayDraw(Overlay overlay, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    //?} else {
    /^@ModifyReceiver(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Overlay;render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"), require = 1)
    private Overlay polydium$beforeOverlayDraw(Overlay overlay, GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    ^///?}
        return HiddenReloadOverlay.beforeDraw(overlay);
    }
}
*///?}
