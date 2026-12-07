package org.polyfrost.polydium.iris.vulkan.compat;

import org.polyfrost.polydium.vulkan.init.VulkanFeature;
import org.polyfrost.polydium.vulkan.init.VulkanPNextStruct;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.Struct;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures2;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class VkFeatures {
	private static final Map<Class<?>, VulkanPNextStruct> STRUCTS = new ConcurrentHashMap<>();

	private VkFeatures() {
	}

	public static VulkanPNextStruct struct(Class<? extends Struct<?>> structClass) {
		return STRUCTS.computeIfAbsent(structClass, VkFeatures::createStruct);
	}

	/**
	 * Builds 26.2's {@link VulkanFeature} the way 26.3's {@code VulkanFeature(struct, name)} does. Fields of
	 * {@link VkPhysicalDeviceFeatures2} live in its nested {@link VkPhysicalDeviceFeatures}; 26.2's VulkanFeature adds the
	 * nesting offset itself.
	 */
	public static VulkanFeature feature(Class<? extends Struct<?>> structClass, String fieldName) {
		Class<?> fieldOwner = structClass == VkPhysicalDeviceFeatures2.class ? VkPhysicalDeviceFeatures.class : structClass;
		return new VulkanFeature(struct(structClass), fieldName, staticInt(fieldOwner, fieldName.toUpperCase(Locale.ROOT)));
	}

	private static VulkanPNextStruct createStruct(Class<?> structClass) {
		try (MemoryStack stack = MemoryStack.stackPush()) {
			Object instance = structClass.getMethod("calloc", MemoryStack.class).invoke(null, stack);
			structClass.getMethod("sType$Default").invoke(instance);
			int sType = (int) structClass.getMethod("sType").invoke(instance);
			return new VulkanPNextStruct(sType, staticInt(structClass, "SIZEOF"));
		} catch (ReflectiveOperationException e) {
			throw new IllegalArgumentException("Not a Vulkan pNext struct: " + structClass.getName(), e);
		}
	}

	private static int staticInt(Class<?> owner, String name) {
		try {
			return owner.getField(name).getInt(null);
		} catch (ReflectiveOperationException e) {
			throw new IllegalArgumentException("No field " + name + " in " + owner.getName(), e);
		}
	}
}
