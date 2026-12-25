package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import org.polyfrost.polydium.vulkan.IrisVulkanGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Iris never initialises its config on Vulkan, so its API would NPE for other mods
@Pseudo
@Mixin(targets = "net.irisshaders.iris.apiimpl.IrisApiV0ConfigImpl", remap = false)
public class MixinIrisVulkanApiConfig {

    @Inject(method = "areShadersEnabled", at = @At("HEAD"), cancellable = true)
    private void polydium$vulkan(CallbackInfoReturnable<Boolean> cir) {
        if (IrisVulkanGate.applied)
            cir.setReturnValue(false);
    }

    @Inject(method = "setShadersEnabledAndApply", at = @At("HEAD"), cancellable = true)
    private void polydium$vulkan(boolean enabled, CallbackInfo ci) {
        if (IrisVulkanGate.applied)
            ci.cancel();
    }
}
