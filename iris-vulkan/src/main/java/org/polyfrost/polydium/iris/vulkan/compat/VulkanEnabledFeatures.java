package org.polyfrost.polydium.iris.vulkan.compat;

public interface VulkanEnabledFeatures {
	FeatureSet iris$getEnabledFeatures();

	void iris$setEnabledFeatures(FeatureSet features);
}
