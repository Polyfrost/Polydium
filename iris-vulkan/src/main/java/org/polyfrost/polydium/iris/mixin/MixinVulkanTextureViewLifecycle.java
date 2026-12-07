package org.polyfrost.polydium.iris.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vulkan.Destroyable;
import com.mojang.blaze3d.vulkan.VulkanCommandEncoder;
import com.mojang.blaze3d.vulkan.VulkanGpuTextureView;
import org.polyfrost.polydium.iris.Iris;
import org.polyfrost.polydium.iris.pipeline.GraphicsBackend;
import org.polyfrost.polydium.iris.vulkan.VulkanRenderBackend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VulkanGpuTextureView.class)
public class MixinVulkanTextureViewLifecycle {
	@WrapOperation(method = "close", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vulkan/VulkanCommandEncoder;queueForDestroy(Lcom/mojang/blaze3d/vulkan/Destroyable;)V"))
	private void iris$releaseFramebuffers(VulkanCommandEncoder encoder, Destroyable view, Operation<Void> original) {
		if (GraphicsBackend.isVulkan()) {
			var framebuffers = ((VulkanRenderBackend) Iris.getRenderBackend()).getRenderPassCache();
			long handle = ((VulkanGpuTextureView) view).vkImageView();
			// Pending clears can still use this view until submission; retire their framebuffers with the view.
			original.call(encoder, (Destroyable) () -> {
				framebuffers.destroyFramebuffers(handle);
				view.destroy();
			});
		} else {
			original.call(encoder, view);
		}
	}
}
