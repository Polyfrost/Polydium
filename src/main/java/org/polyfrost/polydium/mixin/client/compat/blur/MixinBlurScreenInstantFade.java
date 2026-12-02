package org.polyfrost.polydium.mixin.client.compat.blur;

import com.bawnorton.mixinsquared.TargetHandler;
import net.minecraft.client.gui.screens.Screen;
import org.polyfrost.polydium.compat.BlurInstantFade;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Screen.class, priority = 1500)
public abstract class MixinBlurScreenInstantFade {
    @TargetHandler(mixin = "eu.midnightdust.blur.mixin.MixinScreen", name = "blur$onRenderBlurredBackground")
    @Inject(method = "@MixinSquared:Handler", at = @At("TAIL"))
    private void polydium$skipBlurFade(CallbackInfo ci) {
        if (BlurInstantFade.canSkip((Screen) (Object) this)) BlurInstantFade.skipBlurRadius();
    }

    @TargetHandler(mixin = "eu.midnightdust.blur.mixin.MixinScreen", name = "blur$onRenderBackground")
    @Inject(method = "@MixinSquared:Handler", at = @At("TAIL"))
    private void polydium$skipBackgroundFade(CallbackInfo ci) {
        if (BlurInstantFade.canSkip((Screen) (Object) this)) BlurInstantFade.skipBackgroundAlpha();
    }
}
