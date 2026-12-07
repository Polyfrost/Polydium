package org.polyfrost.polydium.iris.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderPassDescriptor;
import com.mojang.blaze3d.systems.CommandEncoderBackend;
import com.mojang.blaze3d.systems.RenderPassBackend;
import org.polyfrost.polydium.iris.Iris;
import org.polyfrost.polydium.iris.pipeline.IrisRenderingPipeline;
import org.polyfrost.polydium.iris.pipeline.WorldRenderPass;
import org.polyfrost.polydium.iris.targets.WorldRenderTargets;
import org.polyfrost.polydium.iris.vertices.ImmediateState;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;
import java.util.OptionalDouble;

@Mixin(CommandEncoder.class)
public abstract class MixinWorldCommandEncoder {

	@WrapOperation(method = "createRenderPass(Lcom/mojang/blaze3d/systems/RenderPassDescriptor;)Lcom/mojang/blaze3d/systems/RenderPass;", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/CommandEncoderBackend;createRenderPass(Lcom/mojang/blaze3d/systems/RenderPassDescriptor;)Lcom/mojang/blaze3d/systems/RenderPassBackend;"))
	private RenderPassBackend iris$worldPass(CommandEncoderBackend backend, RenderPassDescriptor descriptor,
		Operation<RenderPassBackend> original) {
		var pipeline = Iris.getPipelineManager().getPipelineNullable();

		if (!(pipeline instanceof IrisRenderingPipeline iris) || !iris.shouldOverrideShaders() || ImmediateState.bypass || ImmediateState.temporarilyIgnorePass) {
			return original.call(backend, descriptor);
		}

		var main = Minecraft.getInstance().gameRenderer.mainRenderTarget();

		if (descriptor.colorAttachments().isEmpty() || descriptor.colorAttachments().getFirst() == null || descriptor.colorAttachments()
			.getFirst().textureView().texture() != main.getColorTexture()) {
			return original.call(backend, descriptor);
		}

		var phase = iris.getWorldTargetPhase();
		var framebuffer = iris.getWorldTargets().getFramebuffer(phase);
		var colors = framebuffer.getColorViews();
		var depth = phase == WorldRenderTargets.Phase.SHADOW ? framebuffer.getDepthView() : descriptor.depthAttachment() == null ? null : descriptor.depthAttachment()
			.textureView();
		var size = colors.isEmpty() ? framebuffer.getDepthView() : colors.getFirst();
		var area = new RenderPass.RenderArea(0, 0, size.getWidth(0), size.getHeight(0));
		var builder = RenderPassDescriptor.create(descriptor.label()).withRenderArea(area);

		for (var color : colors) {
			builder.withColorAttachment(color, Optional.empty());
		}

		if (depth != null) {
			builder.withDepthAttachment(depth, OptionalDouble.empty());
		}

		var commands = Iris.getRenderBackend().createRenderPass(builder);

		return new WorldRenderPass(iris, commands, area, depth, phase);
	}
}
