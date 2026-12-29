package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.polyfrost.polydium.client.perf.IrisShaders;
import org.polyfrost.polydium.vulkan.VulkanActive;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// Voxy's renderer takes over 1 GB of GPU memory, even while VoxyVulkan doesn't draw it
@Pseudo
@Mixin(targets = "me.cortex.voxy.client.config.VoxyConfig", remap = false)
public class MixinVulkanVoxyConfig {

    @ModifyReturnValue(method = "isRenderingEnabled", at = @At("RETURN"), require = 0)
    private boolean polydium$notWithShaderPack(boolean enabled) {
        return enabled && !(VulkanActive.active && IrisShaders.packInUse());
    }
}
