package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 && < 26.4 {
/*import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanUtils;
import org.lwjgl.vulkan.VK10;
import org.polyfrost.polydium.client.perf.IrisVulkanProtection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VulkanUtils.class)
public class MixinIrisVkProtectionCrash {
    @Inject(method = "crashIfFailure", at = @At("HEAD"), require = 0)
    private static void polydium$countDeviceLoss(VulkanDevice device, int result, String message, CallbackInfo ci) {
        if (result == VK10.VK_ERROR_DEVICE_LOST)
            IrisVulkanProtection.deviceLost();
    }
}
*///?}
