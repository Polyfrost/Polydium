package org.polyfrost.polydium.iris.compat.sodium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderPass;
import net.caffeinemc.mods.sodium.client.gpu.device.context.DrawContext;
import net.caffeinemc.mods.sodium.client.gpu.device.context.VKDrawContext;
import net.caffeinemc.mods.sodium.mixin.core.RenderPassAccessor;
import org.polyfrost.polydium.iris.pipeline.WorldRenderPass;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sodium writes region push constants with raw vkCmdPushConstants against the pipeline layout of a vanilla
 * VulkanRenderPass. Iris world passes have a {@link WorldRenderPass} backend that binds its own pipeline per draw, so
 * the bytes go to that pass instead.
 */
@Mixin(VKDrawContext.class)
public abstract class MixinVKDrawContext extends DrawContext {
	@Inject(method = "setContext", at = @At("HEAD"), cancellable = true, remap = false)
	private void iris$skipVulkanPassLookup(RenderPass pass, RenderPipeline pipeline, CallbackInfo ci) {
		if (((RenderPassAccessor) pass).getBackend() instanceof WorldRenderPass) {
			this.pass = pass;
			ci.cancel();
		}
	}

	@WrapOperation(method = "updateData", at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VK13;nvkCmdPushConstants(Lorg/lwjgl/vulkan/VkCommandBuffer;JIIIJ)V"), remap = false)
	private void iris$pushToWorldPass(VkCommandBuffer commandBuffer, long layout, int stageFlags, int offset, int size, long values,
		Operation<Void> original) {
		if (((RenderPassAccessor) this.pass).getBackend() instanceof WorldRenderPass world) {
			world.pushConstants(MemoryUtil.memByteBuffer(values, size));
		} else {
			original.call(commandBuffer, layout, stageFlags, offset, size, values);
		}
	}
}
