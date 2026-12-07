package org.polyfrost.polydium.iris.mixin;

import org.polyfrost.polydium.vulkan.VulkanCommandEncoder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.lwjgl.vulkan.VkCommandBuffer;

@Mixin(VulkanCommandEncoder.class)
public interface VulkanCommandEncoderAccessor {
	@Invoker("objectInitCommandBuffer")
	public VkCommandBuffer iris$textureInitCommandBuffer();

	@Accessor("currentSubmitIndex")
	public long iris$getCurrentSubmitIndex();

	@Accessor("completedSubmitIndex")
	public long iris$getCompletedSubmitIndex();
}
