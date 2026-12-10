package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanUtils;
import net.minecraft.client.Minecraft;
import org.lwjgl.vulkan.VK10;
import org.polyfrost.polydium.client.perf.PresentThread;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VulkanUtils.class)
public abstract class MixinVulkanDeviceLossStop {
    @Unique
    private static volatile boolean polydium$reported;

    @Inject(method = "crashIfFailure", at = @At("HEAD"))
    private static void polydium$stopOnDeviceLoss(VulkanDevice device, int result, String message, CallbackInfo ci) {
        if (result != VK10.VK_ERROR_DEVICE_LOST) {
            return;
        }

        if (!polydium$reported) {
            polydium$reported = true;
            LoggerFactory.getLogger("polydium/vulkan").error(
                "The GPU stopped responding and the driver reset it ({}). The Vulkan device cannot be used again, closing the game",
                message
            );
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && !PresentThread.isWorker()) {
            minecraft.stop();
        }
    }
}
//?}
