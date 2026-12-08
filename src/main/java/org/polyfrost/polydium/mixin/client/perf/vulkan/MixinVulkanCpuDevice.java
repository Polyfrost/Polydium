package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 && < 26.4 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.backend.vulkan.VulkanBackend;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
//? if >= 26.3 {
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.backend.vulkan.VulkanInstance;
import org.lwjgl.PointerBuffer;
//?} else {
/*import com.mojang.renderpearl.api.device.BackendCreationException;
*///?}

@Mixin(VulkanBackend.class)
public abstract class MixinVulkanCpuDevice {
    @Unique
    private static final boolean ALLOW_CPU_DEVICES = System.getProperty("renderpearl.vulkan.allowcpudevice") != null;

    //? if >= 26.3 {
    @WrapOperation(method = "findPhysicalDevice", at = @At(value = "INVOKE", target = "Lorg/lwjgl/PointerBuffer;get(I)J"))
    private static long polydium$skipCpuDevice(PointerBuffer devices, int index, Operation<Long> original, @Local(argsOnly = true) VulkanInstance instance) {
        long handle = original.call(devices, index);
        if (handle != 0L && polydium$skipCpu(new VkPhysicalDevice(handle, instance.vkInstance()), true))
            return 0L;
        return handle;
    }
    //?} else {
    /*@WrapOperation(method = "findPhysicalDevice", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanBackend;isDeviceSuitable(Lorg/lwjgl/vulkan/VkPhysicalDevice;)Z"))
    private static boolean polydium$skipCpuDevice(VkPhysicalDevice device, Operation<Boolean> original) {
        return original.call(device) && !polydium$skipCpu(device, true);
    }

    @WrapOperation(method = "findPhysicalDevice", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanBackend;throwForMissingRequrements(Lorg/lwjgl/vulkan/VkPhysicalDevice;)V"))
    private static void polydium$noDeviceForCpu(VkPhysicalDevice device, Operation<Void> original) throws BackendCreationException {
        if (polydium$skipCpu(device, false))
            throw new BackendCreationException("No Vulkan capable devices", BackendCreationException.Reason.VULKAN_NO_DEVICE);
        original.call(device);
    }
    *///?}

    @Unique
    private static boolean polydium$skipCpu(VkPhysicalDevice device, boolean log) {
        if (ALLOW_CPU_DEVICES)
            return false;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkPhysicalDeviceProperties properties = VkPhysicalDeviceProperties.calloc(stack);
            VK12.vkGetPhysicalDeviceProperties(device, properties);
            if (properties.deviceType() != VK12.VK_PHYSICAL_DEVICE_TYPE_CPU)
                return false;
            if (log)
                LoggerFactory.getLogger("polydium/vulkan").info("Skipping CPU device: {}", properties.deviceNameString());
            return true;
        }
    }
}
//?}
