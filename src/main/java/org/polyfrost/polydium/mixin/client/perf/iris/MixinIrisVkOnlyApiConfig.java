package org.polyfrost.polydium.mixin.client.perf.iris;

//? if = 26.2 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.irisshaders.iris.mixin.IrisMixinPlugin;
import net.irisshaders.iris.apiimpl.IrisApiV0ConfigImpl;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = IrisApiV0ConfigImpl.class, remap = false)
public class MixinIrisVkOnlyApiConfig {

    @WrapMethod(method = "areShadersEnabled")
    private boolean polydium$vkOnly(Operation<Boolean> original) {
        return !IrisMixinPlugin.usingVulkan && original.call();
    }

    @WrapMethod(method = "setShadersEnabledAndApply")
    private void polydium$vkOnly(boolean enabled, Operation<Void> original) {
        if (!IrisMixinPlugin.usingVulkan)
            original.call(enabled);
    }
}
*///?}
