package org.polyfrost.polydium.mixin.client.compat.cwb;

//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.VulkanInstance;
import com.llamalad7.mixinextras.sugar.Local;
import org.polyfrost.polydium.compat.CwbBorderlessPresent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

@Mixin(VulkanInstance.class)
public abstract class MixinCwbVulkanBorderlessInstance {
    @Shadow
    @Final
    private Set<String> enabledExtensions;

    @Inject(
        method = "<init>",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanDebug;create(IZLjava/util/Set;Ljava/util/Set;)Lcom/mojang/renderpearl/backend/vulkan/VulkanDebug;")
    )
    private void polydium$enableSurfaceCapabilities2(CallbackInfo ci, @Local(ordinal = 0) Set<String> availableExtensions) {
        CwbBorderlessPresent.enableInstanceExtension(availableExtensions, this.enabledExtensions);
    }
}
//?}
