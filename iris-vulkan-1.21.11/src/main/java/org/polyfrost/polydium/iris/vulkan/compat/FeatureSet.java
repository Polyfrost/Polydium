package org.polyfrost.polydium.iris.vulkan.compat;

import org.polyfrost.polydium.vulkan.init.VulkanFeature;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkExtensionProperties;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures2;

import java.nio.IntBuffer;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * 26.2 stand-in for 26.3's {@code com.mojang.renderpearl.backend.vulkan.init.FeatureSet}, built on 26.2's
 * {@link VulkanFeature}. Device conditions are left out because Iris never sets one.
 */
public record FeatureSet(String name, Set<String> extensions, Set<VulkanFeature> features) {
	public FeatureSet(String name, Set<String> extensions, Set<VulkanFeature> features) {
		this.name = name;
		this.extensions = Set.copyOf(extensions);
		this.features = Set.copyOf(features);
	}

	public FeatureSet(String name, Collection<FeatureSet> others) {
		this(name, unionExtensions(others), unionFeatures(others));
	}

	private static Set<String> unionExtensions(Collection<FeatureSet> others) {
		Set<String> extensions = new ObjectOpenHashSet<>();
		for (FeatureSet other : others) {
			extensions.addAll(other.extensions);
		}
		return extensions;
	}

	private static Set<VulkanFeature> unionFeatures(Collection<FeatureSet> others) {
		Set<VulkanFeature> features = new ObjectOpenHashSet<>();
		for (FeatureSet other : others) {
			features.addAll(other.features);
		}
		return features;
	}

	public FeatureSet composite(FeatureSet other) {
		return new FeatureSet(this.name, List.of(this, other));
	}

	public boolean contains(FeatureSet other) {
		return this.extensions.containsAll(other.extensions) && this.features.containsAll(other.features);
	}

	public boolean isSupported(VkPhysicalDevice device) {
		return this.isSupported(device, enumerateExtensions(device));
	}

	public boolean isSupported(VkPhysicalDevice device, Set<String> deviceSupportedExtensions) {
		return deviceSupportedExtensions.containsAll(this.extensions) && this.allFeaturesSupported(device);
	}

	public boolean allFeaturesSupported(VkPhysicalDevice device) {
		return this.unsupportedFeatures(device).isEmpty();
	}

	public Set<String> unsupportedExtensions(Set<String> deviceSupportedExtensions) {
		Set<String> unsupported = new ObjectOpenHashSet<>(this.extensions);
		unsupported.removeAll(deviceSupportedExtensions);
		return Collections.unmodifiableSet(unsupported);
	}

	public Set<String> supportedExtensions(Set<String> deviceSupportedExtensions) {
		Set<String> supported = new ObjectOpenHashSet<>(this.extensions);
		supported.retainAll(deviceSupportedExtensions);
		return Collections.unmodifiableSet(supported);
	}

	public Set<VulkanFeature> unsupportedFeatures(VkPhysicalDevice device) {
		return this.filterFeatures(device, false);
	}

	public Set<VulkanFeature> supportedFeatures(VkPhysicalDevice device) {
		return this.filterFeatures(device, true);
	}

	private Set<VulkanFeature> filterFeatures(VkPhysicalDevice device, boolean supported) {
		if (this.features.isEmpty()) {
			return Set.of();
		}
		Set<VulkanFeature> result = new ObjectOpenHashSet<>();
		try (MemoryStack stack = MemoryStack.stackPush()) {
			VkPhysicalDeviceFeatures2 chain = VkPhysicalDeviceFeatures2.calloc(stack).sType$Default();
			for (VulkanFeature feature : this.features) {
				feature.struct().findOrCreateStructInPNextChain(chain, stack);
			}
			VK12.vkGetPhysicalDeviceFeatures2(device, chain);
			for (VulkanFeature feature : this.features) {
				if (feature.get(chain) == supported) {
					result.add(feature);
				}
			}
		}
		return Collections.unmodifiableSet(result);
	}

	public static Set<String> enumerateExtensions(VkPhysicalDevice device) {
		try (MemoryStack stack = MemoryStack.stackPush()) {
			IntBuffer count = stack.callocInt(1);
			VK12.vkEnumerateDeviceExtensionProperties(device, (String) null, count, null);
			Set<String> extensions = new ObjectOpenHashSet<>();
			try (VkExtensionProperties.Buffer properties = VkExtensionProperties.malloc(count.get(0))) {
				VK12.vkEnumerateDeviceExtensionProperties(device, (String) null, count, properties);
				for (VkExtensionProperties property : properties) {
					extensions.add(property.extensionNameString());
				}
			}
			return extensions;
		}
	}
}
