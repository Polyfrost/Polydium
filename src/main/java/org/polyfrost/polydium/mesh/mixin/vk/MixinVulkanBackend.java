/*
 * Copied from Meshelium (https://github.com/ajz811/Meshelium),
 * versions/mc26.3/common/src/main/java/com/deds/meshelium/mixin/VulkanBackendMixin.java
 * Copyright (C) 2026 Ded811
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.mixin.vk;

//? if >= 26.3 {
import com.mojang.renderpearl.backend.vulkan.VulkanBackend;
import com.mojang.renderpearl.backend.vulkan.VulkanPhysicalDevice;
import com.mojang.renderpearl.backend.vulkan.init.FeatureSet;
import org.lwjgl.vulkan.VkDevice;
import org.polyfrost.polydium.mesh.Nvidium;
import org.polyfrost.polydium.mesh.vk.VkMeshSupport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VulkanBackend.class)
public abstract class MixinVulkanBackend {
    @Inject(method = "createDevice(Lcom/mojang/renderpearl/backend/vulkan/init/FeatureSet;Lcom/mojang/renderpearl/backend/vulkan/VulkanPhysicalDevice;)Lorg/lwjgl/vulkan/VkDevice;", at = @At("HEAD"))
    private static void polydium$recordMeshSupport(FeatureSet enabled, VulkanPhysicalDevice physicalDevice, CallbackInfoReturnable<VkDevice> cir) {
        try {
            VkMeshSupport.onCreateDevice(enabled, physicalDevice);
        } catch (Throwable t) {
            Nvidium.LOGGER.error("VK_EXT_mesh_shader probe failed; mesh terrain stays off", t);
        }
    }
}
//?} else if >= 1.21.11 {
/*//? if >= 26.2 {
import com.mojang.blaze3d.vulkan.VulkanBackend;
import com.mojang.blaze3d.vulkan.VulkanPhysicalDevice;
import com.mojang.blaze3d.vulkan.init.VulkanFeature;
//?} else {
/^import org.polyfrost.polydium.vulkan.VulkanBackend;
import org.polyfrost.polydium.vulkan.VulkanPhysicalDevice;
import org.polyfrost.polydium.vulkan.init.VulkanFeature;
^///?}
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.polyfrost.polydium.mesh.Nvidium;
import org.polyfrost.polydium.mesh.vk.VkMeshSupport;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.List;
import java.util.Set;

@Mixin(VulkanBackend.class)
public abstract class MixinVulkanBackend {
    @Shadow
    private static boolean isFeatureSupported(VkPhysicalDevice vkPhysicalDevice, VulkanFeature feature) {
        throw new AssertionError();
    }

    //? if >= 26.2 {
    @Inject(method = "createDevice(Ljava/util/Collection;Lcom/mojang/blaze3d/vulkan/VulkanPhysicalDevice;Ljava/util/Set;)Lorg/lwjgl/vulkan/VkDevice;", at = @At("HEAD"))
    //?} else
    /^@Inject(method = "createDevice(Ljava/util/Collection;Lorg/polyfrost/polydium/vulkan/VulkanPhysicalDevice;Ljava/util/Set;)Lorg/lwjgl/vulkan/VkDevice;", at = @At("HEAD"))^/
    private static void polydium$recordMeshSupport(Collection<String> extensions, VulkanPhysicalDevice physicalDevice, Set<VulkanFeature> features, CallbackInfoReturnable<VkDevice> cir) {
        try {
            boolean requested = VkMeshSupport.requested();
            boolean mesh = requested && polydium$enable(extensions, features, physicalDevice, VkMeshSupport.MESH_EXTENSION, VkMeshSupport.MESH_FEATURE_LIST);
            boolean fragmentStores = requested && polydium$enable(extensions, features, physicalDevice, null, VkMeshSupport.FRAGMENT_STORES_FEATURE_LIST);
            boolean representative = requested && polydium$enable(extensions, features, physicalDevice, VkMeshSupport.REPRESENTATIVE_EXTENSION, VkMeshSupport.REPRESENTATIVE_FEATURE_LIST);
            VkMeshSupport.onCreateDevice(mesh, fragmentStores, representative, extensions, physicalDevice);
        } catch (Throwable t) {
            Nvidium.LOGGER.error("VK_EXT_mesh_shader probe failed; mesh terrain stays off", t);
        }
    }

    @Unique
    private static boolean polydium$enable(Collection<String> extensions, Set<VulkanFeature> features, VulkanPhysicalDevice physicalDevice, String extension, List<VulkanFeature> wanted) {
        if (extension != null && !physicalDevice.hasDeviceExtension(extension))
            return false;
        for (VulkanFeature feature : wanted) {
            if (!isFeatureSupported(physicalDevice.vkPhysicalDevice(), feature))
                return false;
        }
        if (extension != null && !extensions.contains(extension))
            extensions.add(extension);
        features.addAll(wanted);
        return true;
    }
}
*///?}
