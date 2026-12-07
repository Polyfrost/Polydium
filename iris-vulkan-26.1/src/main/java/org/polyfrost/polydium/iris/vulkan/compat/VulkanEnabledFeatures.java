package org.polyfrost.polydium.iris.vulkan.compat;

/**
 * Implemented on 26.2's VulkanDevice, which unlike 26.3 does not keep the feature set it was created with.
 */
public interface VulkanEnabledFeatures {
	FeatureSet iris$getEnabledFeatures();

	void iris$setEnabledFeatures(FeatureSet features);
}
