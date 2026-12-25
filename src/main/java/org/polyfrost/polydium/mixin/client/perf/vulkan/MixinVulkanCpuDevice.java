package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 && < 26.4 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.backend.vulkan.VulkanBackend;
import com.mojang.renderpearl.backend.vulkan.VulkanInstance;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VulkanBackend.class)
public abstract class MixinVulkanCpuDevice {
    @Shadow
    @Final
    private static Logger LOGGER;

    // vanilla passes over null handles, so a skipped device never counts as found
    @ModifyExpressionValue(method = "findPhysicalDevice", at = @At(value = "INVOKE", target = "Lorg/lwjgl/PointerBuffer;get(I)J", ordinal = 0))
    private static long polydium$skipCpuDevice(long handle, @Local(argsOnly = true) VulkanInstance instance) {
        if (handle == 0L || System.getProperty("renderpearl.vulkan.allowcpudevice") != null) {
            return handle;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkPhysicalDeviceProperties properties = VkPhysicalDeviceProperties.calloc(stack);
            VK12.vkGetPhysicalDeviceProperties(new VkPhysicalDevice(handle, instance.vkInstance()), properties);
            if (properties.deviceType() != VK12.VK_PHYSICAL_DEVICE_TYPE_CPU) {
                return handle;
            }
            LOGGER.info("Skipping CPU device: {}", properties.deviceNameString());
            return 0L;
        }
    }
}
*///?}
