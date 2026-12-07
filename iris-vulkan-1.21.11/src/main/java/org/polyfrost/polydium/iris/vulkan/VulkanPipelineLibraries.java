package org.polyfrost.polydium.iris.vulkan;

import org.polyfrost.polydium.vulkan.VulkanDevice;
import org.polyfrost.polydium.iris.mixin.VulkanDeviceAccessor;
import org.polyfrost.polydium.iris.vulkan.compat.FeatureSet;
import org.polyfrost.polydium.iris.vulkan.compat.VkFeatures;
import org.lwjgl.vulkan.EXTGraphicsPipelineLibrary;
import org.lwjgl.vulkan.KHRPipelineLibrary;
import org.lwjgl.vulkan.VkPhysicalDeviceGraphicsPipelineLibraryFeaturesEXT;

import java.util.Set;

public class VulkanPipelineLibraries {
	// GPL support; much faster pipeline loading :)
	public static final FeatureSet FEATURES = new FeatureSet("Iris graphics pipeline libraries",
		Set.of(EXTGraphicsPipelineLibrary.VK_EXT_GRAPHICS_PIPELINE_LIBRARY_EXTENSION_NAME,
			KHRPipelineLibrary.VK_KHR_PIPELINE_LIBRARY_EXTENSION_NAME),
		Set.of(VkFeatures.feature(VkPhysicalDeviceGraphicsPipelineLibraryFeaturesEXT.class, "graphicsPipelineLibrary")));

	public static boolean isSupported(VulkanDevice device) {
		return ((VulkanDeviceAccessor) device).iris$getEnabledFeatures().contains(FEATURES);
	}
}
