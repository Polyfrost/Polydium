package org.polyfrost.polydium.iris.mixin;

import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.polyfrost.polydium.iris.Iris;
import org.polyfrost.polydium.iris.backend.ForwardingRenderPass;
import org.polyfrost.polydium.iris.pbr.TextureTracker;
import org.polyfrost.polydium.iris.pipeline.WorldRenderPass;
import org.polyfrost.polydium.iris.pipeline.WorldRenderingPipeline;
import org.polyfrost.polydium.vulkan.VulkanRenderPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// No frontend RenderPass class before 26.1, so hook every pass a caller can hold. WorldRenderPass stores binds without forwarding.
@Mixin(value = {VulkanRenderPass.class, ForwardingRenderPass.class, WorldRenderPass.class}, remap = false)
public class MixinGlRenderPass {
	@Inject(method = "bindTexture", at = @At("HEAD"))
	private void iris$bind(String name, GpuTextureView textureView, GpuSampler sampler, CallbackInfo ci) {
		if (name.equals("Sampler0") || name.equals("u_BlockTex") || name.equals("u_MainSampler")) {
			TextureTracker.INSTANCE.bindTexture(textureView == null ? null : textureView.texture());

			WorldRenderingPipeline irp = Iris.getPipelineManager().getPipelineNullable();

			if (textureView != null && irp != null) {
				irp.onSetAlbedoTex(textureView);
			}
		}
	}
}
