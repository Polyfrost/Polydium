package org.polyfrost.polydium.irisvk.mixin;

import net.caffeinemc.mods.sodium.api.config.structure.ConfigBuilder;
import net.irisshaders.iris.compat.sodium.config.IrisConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Drops stock Iris's "shaders need OpenGL" Sodium page; ours registers the real one.
 */
@Mixin(value = IrisConfig.class, remap = false)
public class MixinStockIrisConfig {
    @Inject(method = "registerConfigLate", at = @At("HEAD"), cancellable = true)
    private void polydium$skipPlaceholder(ConfigBuilder builder, CallbackInfo ci) {
        ci.cancel();
    }
}
