package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.3 {
import com.mojang.renderpearl.backend.vulkan.VulkanInstance;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.util.Util;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.BorderlessPresent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

@Mixin(VulkanInstance.class)
public abstract class MixinVulkanBorderlessInstance {
    @Shadow
    @Final
    private Set<String> enabledExtensions;

    @Inject(
        method = "<init>",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanDebug;create(IZLjava/util/Set;Ljava/util/Set;)Lcom/mojang/renderpearl/backend/vulkan/VulkanDebug;")
    )
    private void polydium$enableSurfaceCapabilities2(CallbackInfo ci, @Local(ordinal = 0) Set<String> availableExtensions) {
        BorderlessPresent.instanceExtensionEnabled = PolydiumToggles.experimentalBorderless && Util.getPlatform() == Util.OS.WINDOWS && availableExtensions.contains(BorderlessPresent.INSTANCE_EXTENSION);
        if (BorderlessPresent.instanceExtensionEnabled)
            this.enabledExtensions.add(BorderlessPresent.INSTANCE_EXTENSION);
    }
}
//?}
