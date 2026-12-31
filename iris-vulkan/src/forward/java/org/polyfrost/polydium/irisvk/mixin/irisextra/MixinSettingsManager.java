package org.polyfrost.polydium.irisvk.mixin.irisextra;

import fr.madu59.irisextra.client.config.SettingsManager;
import org.polyfrost.polydium.irisvk.irisextra.ShadowFaceCulling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SettingsManager.class, remap = false)
public class MixinSettingsManager {
    @Inject(method = "saveSettings", at = @At("RETURN"))
    private static void polydium$applyCulling(CallbackInfo ci) {
        ShadowFaceCulling.settingsSaved();
    }
}
