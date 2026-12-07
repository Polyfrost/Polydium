package org.polyfrost.polydium.iris.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.CommandEncoderBackend;
import com.mojang.blaze3d.systems.RenderPassBackend;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.polyfrost.polydium.iris.pipeline.WorldRenderPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Supplier;

@Mixin(CommandEncoder.class)
public abstract class MixinWorldCommandEncoder {

	@WrapOperation(method = "createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalInt;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/blaze3d/systems/RenderPass;", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/CommandEncoderBackend;createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalInt;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/blaze3d/systems/RenderPassBackend;"))
	private RenderPassBackend iris$worldPass(CommandEncoderBackend backend, Supplier<String> label, GpuTextureView colorTexture,
		OptionalInt clearColor, GpuTextureView depthTexture, OptionalDouble clearDepth, Operation<RenderPassBackend> original) {
		var pass = WorldRenderPass.open(label, colorTexture, depthTexture);
		return pass != null ? pass : original.call(backend, label, colorTexture, clearColor, depthTexture, clearDepth);
	}
}
