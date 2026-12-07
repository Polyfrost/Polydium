package org.polyfrost.polydium.iris.vulkan;

import org.polyfrost.polydium.vulkan.init.VulkanFeature;
import org.polyfrost.polydium.iris.vulkan.compat.FeatureSet;
import org.polyfrost.polydium.iris.vulkan.compat.VulkanEnabledFeatures;
import org.lwjgl.vulkan.EXTShaderSubgroupPartitioned;
import org.lwjgl.vulkan.KHRComputeShaderDerivatives;
import org.lwjgl.vulkan.KHRPortabilitySubset;
import org.lwjgl.vulkan.NVComputeShaderDerivatives;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPhysicalDeviceComputeShaderDerivativesFeaturesKHR;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures2;
import org.lwjgl.vulkan.VkPhysicalDevicePortabilitySubsetFeaturesKHR;
import org.lwjgl.vulkan.VkPhysicalDeviceShaderSubgroupPartitionedFeaturesEXT;
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan11Features;
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan12Features;

import java.util.HashSet;
import java.util.Set;

import static org.polyfrost.polydium.iris.vulkan.compat.VkFeatures.feature;

public class VulkanShaderFeatures {
	private static final Class<VkPhysicalDeviceFeatures2> VK10 = VkPhysicalDeviceFeatures2.class;
	private static final Class<VkPhysicalDeviceVulkan11Features> VK11 = VkPhysicalDeviceVulkan11Features.class;
	private static final Class<VkPhysicalDeviceVulkan12Features> VK12 = VkPhysicalDeviceVulkan12Features.class;
	private static final Class<VkPhysicalDevicePortabilitySubsetFeaturesKHR> PORTABILITY = VkPhysicalDevicePortabilitySubsetFeaturesKHR.class;

	public static final FeatureSet RENDERING = new FeatureSet("Iris attachment blending", Set.of(),
		Set.of(feature(VK10, "independentBlend"),
			feature(VK10, "fragmentStoresAndAtomics"),
			feature(VK10, "vertexPipelineStoresAndAtomics"),
			feature(VK10, "shaderStorageImageWriteWithoutFormat")));
	// Enabled when the device has the extension (MoltenVK), like 26.3's requiredIfExtensionsAvailable sets.
	public static final FeatureSet PORTABILITY_SUBSET = new FeatureSet("Vulkan Portability Subset (Iris)",
		Set.of(KHRPortabilitySubset.VK_KHR_PORTABILITY_SUBSET_EXTENSION_NAME),
		Set.of(feature(PORTABILITY, "triangleFans"),
			feature(PORTABILITY, "mutableComparisonSamplers"),
			feature(PORTABILITY, "vertexAttributeAccessBeyondStride"),
			feature(PORTABILITY, "imageViewFormatSwizzle")));
	public static final FeatureSet DESCRIPTOR_HEAP = new FeatureSet("Iris descriptor heap", Set.of(),
		Set.of(feature(VK12, "descriptorBindingSampledImageUpdateAfterBind"),
			feature(VK12, "descriptorBindingStorageBufferUpdateAfterBind"),
			feature(VK12, "descriptorBindingPartiallyBound"),
			feature(VK12, "descriptorBindingUpdateUnusedWhilePending"),
			feature(VK10, "shaderStorageBufferArrayDynamicIndexing"),
			feature(VK10, "shaderSampledImageArrayDynamicIndexing")));
	public static final FeatureSet GEOMETRY = new FeatureSet("Iris geometry shaders", Set.of(),
		Set.of(feature(VK10, "geometryShader")));
	public static final FeatureSet TESSELLATION = new FeatureSet("Iris tessellation shaders", Set.of(),
		Set.of(feature(VK10, "tessellationShader")));
	public static final FeatureSet REQUIRED = new FeatureSet("Iris Vulkan requirements", Set.of(RENDERING, DESCRIPTOR_HEAP));
	private static final Set<VulkanFeature> OPTIONAL_FEATURES = Set.of(
		feature(VK10, "shaderStorageImageExtendedFormats"),
		feature(VK10, "shaderInt64"),
		feature(VK10, "shaderInt16"),
		feature(VK11, "storageBuffer16BitAccess"),
		feature(VK11, "uniformAndStorageBuffer16BitAccess"),
		feature(VK11, "storagePushConstant16"),
		feature(VK11, "storageInputOutput16"),
		feature(VK12, "storageBuffer8BitAccess"),
		feature(VK12, "shaderFloat16"),
		feature(VK12, "shaderSubgroupExtendedTypes"),
		feature(VK12, "shaderInt8"));
	private static final Set<String> DERIVATIVE_EXTENSIONS = Set.of(
		KHRComputeShaderDerivatives.VK_KHR_COMPUTE_SHADER_DERIVATIVES_EXTENSION_NAME,
		NVComputeShaderDerivatives.VK_NV_COMPUTE_SHADER_DERIVATIVES_EXTENSION_NAME,
		EXTShaderSubgroupPartitioned.VK_EXT_SHADER_SUBGROUP_PARTITIONED_EXTENSION_NAME);

	public static FeatureSet getOptionalFeatures(VkPhysicalDevice device) {
		var extensions = new HashSet<>(FeatureSet.enumerateExtensions(device));
		extensions.retainAll(DERIVATIVE_EXTENSIONS);
		var features = new HashSet<>(OPTIONAL_FEATURES);
		if (!extensions.isEmpty()) {
			features.add(feature(VkPhysicalDeviceComputeShaderDerivativesFeaturesKHR.class, "computeDerivativeGroupQuads"));
			features.add(feature(VkPhysicalDeviceComputeShaderDerivativesFeaturesKHR.class, "computeDerivativeGroupLinear"));
			features.add(feature(VkPhysicalDeviceShaderSubgroupPartitionedFeaturesEXT.class, "shaderSubgroupPartitioned"));
		}

		var optional = new FeatureSet("Iris optional shader features", extensions, features);
		return new FeatureSet(optional.name(), extensions, optional.supportedFeatures(device));
	}

	public static boolean isSupported(FeatureSet feature) {
		return ((VulkanEnabledFeatures) VulkanCommandBridge.getDevice()).iris$getEnabledFeatures().contains(feature);
	}
}
