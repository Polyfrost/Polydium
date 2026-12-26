package org.polyfrost.polydium.mixin.client.perf.iris;

//? if = 26.2 {
/*import net.irisshaders.iris.compat.sodium.config.ShaderPackScreenPlaceholder;
import net.irisshaders.iris.mixin.IrisMixinPlugin;
import org.polyfrost.polydium.compat.IrisModMenuPlaceholder;
import org.polyfrost.polydium.vulkan.IrisVulkanGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.compat.modmenu.ModMenuIntegration", remap = false)
public class MixinIrisVkOnlyModMenu {

    @Inject(method = "getModConfigScreenFactory", at = @At("HEAD"), cancellable = true)
    private void polydium$vkOnly(CallbackInfoReturnable<Object> cir) throws ClassNotFoundException {
        if (IrisMixinPlugin.usingVulkan && !IrisVulkanGate.applied)
            cir.setReturnValue(IrisModMenuPlaceholder.factory(getClass().getClassLoader(), ShaderPackScreenPlaceholder::new));
    }
}
*///?}
