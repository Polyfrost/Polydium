package org.polyfrost.polydium.iris.vulkan;

import com.mojang.blaze3d.systems.RenderSystem;
import org.polyfrost.polydium.vulkan.VulkanCommandEncoder;
import org.polyfrost.polydium.vulkan.VulkanDevice;
import org.polyfrost.polydium.iris.mixin.GpuDeviceAccessor;
import org.polyfrost.polydium.iris.mixinterface.VulkanPipelineCacheAccess;
import org.lwjgl.vulkan.VkCommandBuffer;

public class VulkanCommandBridge {
	public static VulkanDevice getDevice() {
		return (VulkanDevice) ((GpuDeviceAccessor) RenderSystem.getDevice()).getBackend();
	}

	public static VulkanCommandEncoder encoder() {
		return getDevice().createCommandEncoder();
	}

	public static VkCommandBuffer commandBuffer() {
		return encoder().commandBuffer();
	}

	public static long pipelineCache() {
		return ((VulkanPipelineCacheAccess) getDevice()).iris$getPipelineCache();
	}

	public static void deleteWhenDone(Runnable destructor) {
		encoder().queueForDestroy(destructor::run);
	}
}
