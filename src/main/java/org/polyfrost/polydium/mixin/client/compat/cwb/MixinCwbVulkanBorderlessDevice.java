package org.polyfrost.polydium.mixin.client.compat.cwb;

//? if >= 26.3 {
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanBackend;
import com.mojang.renderpearl.backend.vulkan.init.FeatureSet;
import org.polyfrost.polydium.compat.CwbBorderlessPresent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

@Mixin(VulkanBackend.class)
public abstract class MixinCwbVulkanBorderlessDevice {
    @Unique
    private static final FeatureSet polydium$FULL_SCREEN_EXCLUSIVE =
            new FeatureSet("Full Screen Exclusive Control", Set.of(CwbBorderlessPresent.DEVICE_EXTENSION), Set.of());

    @Inject(
            //? if >= 26.4 {
            method = "createDevice(Ljava/lang/String;ILcom/mojang/renderpearl/api/device/GpuDebugOptions;)Lcom/mojang/renderpearl/api/device/GpuDevice;",
            //?} else {
            /*method = "createDevice(Lcom/mojang/renderpearl/api/device/GpuDebugOptions;)Lcom/mojang/renderpearl/api/device/GpuDevice;",
            *///?}
            at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanBackend;findPhysicalDevice(Lcom/mojang/renderpearl/backend/vulkan/VulkanInstance;Ljava/util/Set;Ljava/util/Set;)Lcom/mojang/renderpearl/backend/vulkan/VulkanPhysicalDevice;")
    )
    private void polydium$addFullScreenExclusive(CallbackInfoReturnable<GpuDevice> cir, @Local(ordinal = 2) Set<FeatureSet> optional) {
        if (CwbBorderlessPresent.instanceExtensionEnabled)
            optional.add(polydium$FULL_SCREEN_EXCLUSIVE);
    }

    @ModifyArg(
            //? if >= 26.4 {
            method = "createDevice(Ljava/lang/String;ILcom/mojang/renderpearl/api/device/GpuDebugOptions;)Lcom/mojang/renderpearl/api/device/GpuDevice;",
            //?} else {
            /*method = "createDevice(Lcom/mojang/renderpearl/api/device/GpuDebugOptions;)Lcom/mojang/renderpearl/api/device/GpuDevice;",
            *///?}
            at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanDevice;<init>(Lcom/mojang/renderpearl/backend/vulkan/VulkanInstance;Lcom/mojang/renderpearl/backend/vulkan/VulkanPhysicalDevice;Lcom/mojang/renderpearl/backend/vulkan/init/FeatureSet;Lorg/lwjgl/vulkan/VkDevice;JLcom/mojang/renderpearl/backend/vulkan/checkpoints/CheckpointExtension;)V"),
            index = 2
    )
    private FeatureSet polydium$recordFullScreenExclusive(FeatureSet enabled) {
        CwbBorderlessPresent.deviceSupported = enabled.extensions().contains(CwbBorderlessPresent.DEVICE_EXTENSION);
        return enabled;
    }
}
//?} else if >= 26.2 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.backend.vulkan.VulkanBackend;
import com.mojang.renderpearl.backend.vulkan.VulkanPhysicalDevice;
import org.lwjgl.vulkan.VkDevice;
import org.polyfrost.polydium.compat.CwbBorderlessPresent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;
import java.util.Set;

@Mixin(VulkanBackend.class)
public abstract class MixinCwbVulkanBorderlessDevice {
    @WrapOperation(
        method = "createDevice(JLcom/mojang/renderpearl/api/pipeline/ShaderSource;Lcom/mojang/blaze3d/shaders/GpuDebugOptions;Ljava/lang/Runnable;)Lcom/mojang/renderpearl/api/device/GpuDevice;",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanBackend;createDevice(Ljava/util/Collection;Lcom/mojang/renderpearl/backend/vulkan/VulkanPhysicalDevice;Ljava/util/Set;)Lorg/lwjgl/vulkan/VkDevice;")
    )
    private VkDevice polydium$addFullScreenExclusive(Collection<String> extensions, VulkanPhysicalDevice physicalDevice, Set<?> features, Operation<VkDevice> original) {
        CwbBorderlessPresent.enableDeviceExtension(extensions, physicalDevice.hasDeviceExtension(CwbBorderlessPresent.DEVICE_EXTENSION));
        return original.call(extensions, physicalDevice, features);
    }
}
*///?}
