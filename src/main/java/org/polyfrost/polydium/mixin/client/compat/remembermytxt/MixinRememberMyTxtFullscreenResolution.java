package org.polyfrost.polydium.mixin.client.compat.remembermytxt;

import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(value = Options.class, priority = 1100)
public abstract class MixinRememberMyTxtFullscreenResolution {
    @Shadow(remap = false)
    private Map<String, String> unacceptedOptions;

    @Inject(method = "save", at = @At("HEAD"))
    private void polydium$dropFullscreenResolution(CallbackInfo ci) {
        if (unacceptedOptions != null)
            unacceptedOptions.remove("fullscreenResolution");
    }
}
