package org.polyfrost.polydium.iris.mixin;

import org.polyfrost.polydium.vulkan.VulkanGpuTexture;
import org.polyfrost.polydium.iris.Iris;
import org.polyfrost.polydium.iris.pbr.TextureTracker;
import org.polyfrost.polydium.iris.pbr.texture.PBRTextureManager;
import org.polyfrost.polydium.iris.pipeline.GraphicsBackend;
import org.polyfrost.polydium.iris.vulkan.VulkanRenderBackend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VulkanGpuTexture.class)
public class MixinVulkanTextureLifecycle {
	@Inject(method = "close", at = @At("HEAD"))
	private void iris$releaseTrackedTexture(CallbackInfo ci) {
		var texture = (VulkanGpuTexture) (Object) this;
		if (GraphicsBackend.isVulkan()) {
			((VulkanRenderBackend) Iris.getRenderBackend()).onDeleteTexture(texture);
		}

		TextureTracker.INSTANCE.onDeleteTexture(texture);
		PBRTextureManager.INSTANCE.onDeleteTexture(texture);
	}
}
