package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.polyfrost.polydium.vulkan.IrisVulkanGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// Voxy calls into Iris whenever it's installed, but the OpenGL version of Iris never starts on the Vulkan backend
@Pseudo
@Mixin(targets = "me.cortex.voxy.client.core.util.IrisUtil", remap = false)
public class MixinVulkanVoxyIris {

    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE", target = "Lnet/fabricmc/loader/api/FabricLoader;isModLoaded(Ljava/lang/String;)Z"), require = 0)
    private static boolean polydium$noIris(boolean installed) {
        return installed && !IrisVulkanGate.applied;
    }
}
