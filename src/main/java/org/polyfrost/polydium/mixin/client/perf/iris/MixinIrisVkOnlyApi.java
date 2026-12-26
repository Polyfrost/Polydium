package org.polyfrost.polydium.mixin.client.perf.iris;

//? if = 26.2 {
/*import net.irisshaders.iris.mixin.IrisMixinPlugin;
import net.irisshaders.iris.apiimpl.IrisApiV0Impl;
import net.irisshaders.iris.compat.sodium.config.ShaderPackScreenPlaceholder;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = IrisApiV0Impl.class, remap = false)
public class MixinIrisVkOnlyApi {

    @Inject(method = "openMainIrisScreenObj", at = @At("HEAD"), cancellable = true)
    private void polydium$vkOnly(Object parent, CallbackInfoReturnable<Object> cir) {
        if (IrisMixinPlugin.usingVulkan)
            cir.setReturnValue(new ShaderPackScreenPlaceholder((Screen) parent));
    }
}
*///?}
