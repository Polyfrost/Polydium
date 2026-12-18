package org.polyfrost.polydium.mixin.client.perf.shieldstatus;

//? if >= 1.21.8 {
//? if >= 26.1 {
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
//?} else {
/*import net.minecraft.client.gui.render.state.GuiItemRenderState;
import net.minecraft.client.gui.render.state.GuiRenderState;
*///?}
import org.polyfrost.polydium.client.perf.ShieldStatusGuiKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderState.class)
public class MixinShieldStatusGuiKey {
    // Before the identity joins the frame's item set, so atlas space checks see the final key
    @Inject(method = /*? if >= 26.1 {*/"addItem"/*?} else {*//*"submitItem"*//*?}*/, at = @At("HEAD"))
    private void polydium$keyShield(GuiItemRenderState itemState, CallbackInfo ci) {
        ShieldStatusGuiKey.append(itemState.itemStackRenderState());
    }
}
//?}
