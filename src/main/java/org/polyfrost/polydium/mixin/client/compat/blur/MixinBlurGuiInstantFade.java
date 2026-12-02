package org.polyfrost.polydium.mixin.client.compat.blur;

import com.bawnorton.mixinsquared.TargetHandler;
import eu.midnightdust.blur.Blur;
import net.minecraft.client.Minecraft;
//? if >= 26.2 {
import net.minecraft.client.gui.Gui;
//?} else
/*import net.minecraft.client.renderer.GameRenderer;*/
import org.polyfrost.polydium.compat.BlurInstantFade;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//? if >= 26.2 {
@Mixin(value = Gui.class, priority = 1500)
//?} else
/*@Mixin(value = GameRenderer.class, priority = 1500)*/
public abstract class MixinBlurGuiInstantFade {
    @TargetHandler(mixin = "eu.midnightdust.blur.mixin.MixinGui", name = "blur$beforeRenderScreen1")
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"))
    private void polydium$skipFades(CallbackInfoReturnable<?> cir) {
        if (Blur.getCurrentScreen() == null && Minecraft.getInstance().level != null) {
            BlurInstantFade.skipBlurRadius();
            BlurInstantFade.skipBackgroundAlpha();
        }
    }
}
