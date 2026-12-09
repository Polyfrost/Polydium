package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 && < 26.3 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.device.BackendCreationException;
import com.mojang.renderpearl.backend.vulkan.VulkanBackend;
import com.mojang.renderpearl.backend.vulkan.VulkanPhysicalDevice;
import com.mojang.blaze3d.vulkan.init.VulkanFeature;
import com.mojang.blaze3d.vulkan.init.VulkanPNextStruct;
import com.mojang.logging.LogUtils;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPhysicalDevicePortabilitySubsetFeaturesKHR;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.Set;

@Mixin(VulkanBackend.class)
public abstract class MixinVulkanPortabilityTriangleFans {
    @Unique
    private static final VulkanFeature polydium$TRIANGLE_FANS = new VulkanFeature(
        new VulkanPNextStruct(1000163000, VkPhysicalDevicePortabilitySubsetFeaturesKHR.SIZEOF),
        "triangleFans",
        VkPhysicalDevicePortabilitySubsetFeaturesKHR.TRIANGLEFANS
    );

    @Shadow
    private static boolean isFeatureSupported(VkPhysicalDevice vkPhysicalDevice, VulkanFeature feature) {
        throw new AssertionError();
    }

    @Inject(method = "isDeviceSuitable", at = @At("RETURN"), cancellable = true)
    private static void polydium$requireTriangleFans(VkPhysicalDevice vkPhysicalDevice, CallbackInfoReturnable<Boolean> cir) throws BackendCreationException {
        if (!cir.getReturnValue()) {
            return;
        }
        try (VulkanPhysicalDevice physicalDevice = new VulkanPhysicalDevice(vkPhysicalDevice)) {
            if (physicalDevice.hasDeviceExtension("VK_KHR_portability_subset") && !isFeatureSupported(vkPhysicalDevice, polydium$TRIANGLE_FANS)) {
                LogUtils.getLogger().warn("Device [{}] does not have required feature [triangleFans]", physicalDevice.deviceName());
                cir.setReturnValue(false);
            }
        }
    }

    @WrapOperation(
        method = "createDevice(JLcom/mojang/renderpearl/api/pipeline/ShaderSource;Lcom/mojang/blaze3d/shaders/GpuDebugOptions;Ljava/lang/Runnable;)Lcom/mojang/renderpearl/api/device/GpuDevice;",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanBackend;createDevice(Ljava/util/Collection;Lcom/mojang/renderpearl/backend/vulkan/VulkanPhysicalDevice;Ljava/util/Set;)Lorg/lwjgl/vulkan/VkDevice;")
    )
    private VkDevice polydium$enableTriangleFans(Collection<String> extensions, VulkanPhysicalDevice physicalDevice, Set<VulkanFeature> features, Operation<VkDevice> original) {
        if (extensions.contains("VK_KHR_portability_subset")) {
            features.add(polydium$TRIANGLE_FANS);
        }
        return original.call(extensions, physicalDevice, features);
    }
}
*///?}
