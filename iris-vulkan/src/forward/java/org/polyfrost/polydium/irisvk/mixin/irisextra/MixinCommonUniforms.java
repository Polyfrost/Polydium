package org.polyfrost.polydium.irisvk.mixin.irisextra;

import fr.madu59.irisextra.client.config.SettingsManager;
import fr.madu59.irisextra.client.uniforms.CustomUniformRegistry;
import org.polyfrost.polydium.iris.gl.uniform.UniformHolder;
import org.polyfrost.polydium.iris.shaderpack.IdMap;
import org.polyfrost.polydium.iris.shaderpack.properties.PackDirectives;
import org.polyfrost.polydium.iris.uniforms.CommonUniforms;
import org.polyfrost.polydium.iris.uniforms.FrameUpdateNotifier;
import org.polyfrost.polydium.irisvk.irisextra.StockUniformHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CommonUniforms.class, remap = false)
public class MixinCommonUniforms {
    @Inject(method = "addNonDynamicUniforms", at = @At("RETURN"))
    private static void polydium$addCustomUniforms(UniformHolder uniforms, IdMap idMap, PackDirectives directives,
            FrameUpdateNotifier updateNotifier, CallbackInfo ci) {
        if (SettingsManager.CUSTOM_DEFINES_AND_UNIFORMS.getValue()) {
            CustomUniformRegistry.applyTo(new StockUniformHolder(uniforms));
        }
    }
}
