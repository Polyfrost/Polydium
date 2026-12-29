package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import net.irisshaders.iris.config.IrisConfig;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.vulkan.IrisVulkanGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// The OpenGL version of Iris never loads its config on the Vulkan backend, but mods like Better Clouds ask it whether shaders are on
@Pseudo
@Mixin(targets = "net.irisshaders.iris.Iris", remap = false)
public class MixinIrisVulkanNoConfig {
    @Shadow
    private static @Nullable IrisConfig irisConfig;

    @Inject(method = "getIrisConfig", at = @At("HEAD"))
    private static void polydium$shadersOff(CallbackInfoReturnable<IrisConfig> cir) {
        if (irisConfig != null || !IrisVulkanGate.applied) return;
        // without a path, nothing can save it over the player's settings
        irisConfig = new IrisConfig(null, null);
        irisConfig.setShadersEnabled(false);
    }
}
