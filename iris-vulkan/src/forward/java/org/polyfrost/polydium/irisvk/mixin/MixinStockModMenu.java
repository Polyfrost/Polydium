package org.polyfrost.polydium.irisvk.mixin;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import net.irisshaders.iris.compat.modmenu.ModMenuIntegration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Opens our shader pack screen from stock Iris's Mod Menu entry; the stock screen needs the OpenGL renderer.
 */
@Mixin(value = ModMenuIntegration.class, remap = false)
public class MixinStockModMenu {
    @Inject(method = "getModConfigScreenFactory", at = @At("HEAD"), cancellable = true)
    private void polydium$forwardScreen(CallbackInfoReturnable<ConfigScreenFactory<?>> cir) {
        cir.setReturnValue(new org.polyfrost.polydium.iris.compat.modmenu.ModMenuIntegration().getModConfigScreenFactory());
    }
}
