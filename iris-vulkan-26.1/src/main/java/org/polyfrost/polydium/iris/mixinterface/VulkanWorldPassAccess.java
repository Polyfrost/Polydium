package org.polyfrost.polydium.iris.mixinterface;

import org.polyfrost.polydium.vulkan.compat.RenderPassDescriptor;
import com.mojang.blaze3d.systems.RenderPassBackend;
import org.polyfrost.polydium.iris.vulkan.VulkanTextureState;
import org.polyfrost.polydium.iris.vulkan.VulkanWorldCommands;

public interface VulkanWorldPassAccess {
	RenderPassBackend iris$createRenderPass(RenderPassDescriptor descriptor);

	void iris$setWorldPass(VulkanWorldCommands pass);

	void iris$setTextureState(VulkanTextureState textures);
}
