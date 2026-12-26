package org.polyfrost.polydium.mixin.client.perf.iris;

//? if = 26.2 {
/*import net.irisshaders.iris.mixin.IrisMixinPlugin;
import net.irisshaders.iris.apiimpl.IrisApiV0ConfigImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = IrisApiV0ConfigImpl.class, remap = false)
public class MixinIrisVkOnlyApiConfig {

    @Inject(method = "areShadersEnabled", at = @At("HEAD"), cancellable = true)
    private void polydium$vkOnly(CallbackInfoReturnable<Boolean> cir) {
        if (IrisMixinPlugin.usingVulkan)
            cir.setReturnValue(false);
    }

    @Inject(method = "setShadersEnabledAndApply", at = @At("HEAD"), cancellable = true)
    private void polydium$vkOnly(boolean enabled, CallbackInfo ci) {
        if (IrisMixinPlugin.usingVulkan)
            ci.cancel();
    }
}
*///?}
