package org.polyfrost.polydium.irisvk.mixin.irisextra;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import fr.madu59.irisextra.client.config.SettingsManager;
import fr.madu59.irisextra.client.defines.CustomDefineRegistry;
import org.polyfrost.polydium.iris.gl.shader.StandardMacros;
import org.polyfrost.polydium.iris.helpers.StringPair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = StandardMacros.class, remap = false)
public class MixinStandardMacros {
    @ModifyReturnValue(method = "createStandardEnvironmentDefines", at = @At("RETURN"))
    private static ImmutableList<StringPair> polydium$addCustomDefines(ImmutableList<StringPair> original) {
        if (!SettingsManager.CUSTOM_DEFINES_AND_UNIFORMS.getValue()) return original;
        ImmutableList.Builder<StringPair> defines = ImmutableList.<StringPair>builder().addAll(original);
        CustomDefineRegistry.getRegisteredDefines()
                .forEach((key, value) -> defines.add(new StringPair(key, value == null ? "" : value)));
        return defines.build();
    }
}
