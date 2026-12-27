package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.8 {
import net.minecraft.client.gui.navigation.ScreenRectangle;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.ScreenArea;
//?} else {
/*import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.ScreenArea;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.RandomAccess;

@Mixin(GuiRenderState.class)
public class MixinGuiIntersectionIndexed {
    @Inject(method = "hasIntersection", at = @At("HEAD"), cancellable = true)
    private void polydium$indexedIntersection(ScreenRectangle rectangle, List<? extends ScreenArea> areas, CallbackInfoReturnable<Boolean> cir) {
        if (!(areas instanceof RandomAccess)) {
            return;
        }
        for (int i = 0; i < areas.size(); i++) {
            ScreenRectangle bounds = areas.get(i).bounds();
            if (bounds != null && bounds.intersects(rectangle)) {
                cir.setReturnValue(true);
                return;
            }
        }
        cir.setReturnValue(false);
    }
}
//?}
