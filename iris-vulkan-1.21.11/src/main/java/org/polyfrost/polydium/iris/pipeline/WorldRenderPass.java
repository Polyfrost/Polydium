package org.polyfrost.polydium.iris.pipeline;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.polyfrost.polydium.iris.Iris;
import org.polyfrost.polydium.iris.backend.ForwardingRenderPass;
import org.polyfrost.polydium.iris.backend.IrisGpuFormats;
import org.polyfrost.polydium.iris.backend.IrisRenderPass;
import org.polyfrost.polydium.iris.backend.MinecraftRenderPass;
import org.polyfrost.polydium.iris.backend.TextureViewAndSampler;
import org.polyfrost.polydium.iris.backend.WorldPassCommands;
import org.polyfrost.polydium.iris.targets.ColorAttachmentPlan;
import org.polyfrost.polydium.iris.targets.WorldRenderTargets;
import org.polyfrost.polydium.iris.uniforms.SystemTimeUniforms;
import org.polyfrost.polydium.iris.vertices.ImmediateState;
import org.polyfrost.polydium.iris.vertices.IrisVertexFormats;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryUtil;
import org.polyfrost.polydium.vulkan.compat.RenderArea;
import org.polyfrost.polydium.vulkan.compat.RenderPassDescriptor;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Backend of a world {@link com.mojang.blaze3d.systems.RenderPass} while a shader pack is active. Vanilla pipelines and
 * name-bound resources arrive here and are drawn with the matching Iris world shader instead.
 */
public class WorldRenderPass extends ForwardingRenderPass {
	private static final Set<String> UNMAPPED_PIPELINES = new HashSet<>();
	private final IrisRenderingPipeline iris;
	private final WorldPassCommands commands;
	private final IrisRenderPass renderPass;
	private final WorldRenderTargets.Phase phase;
	private final GpuTextureView depth;
	private final RenderArea area;
	private final Map<String, Object> uniforms = new HashMap<>();
	private final Map<String, Object> resources = new HashMap<>();
	private ColorAttachmentPlan attachmentPlan;
	private IrisRenderPipeline pipeline;
	private ByteBuffer pushConstants;
	private boolean constantsPushed;

	public WorldRenderPass(IrisRenderingPipeline iris, WorldPassCommands commands, RenderArea area, GpuTextureView depth,
		WorldRenderTargets.Phase phase) {
		super(commands);
		this.iris = iris;
		this.commands = commands;
		this.renderPass = new MinecraftRenderPass(commands);
		this.area = area;
		this.depth = depth;
		this.phase = phase;
		this.attachmentPlan = iris.getWorldTargets().getAttachmentPlan(phase);
	}

	/**
	 * Opens a world pass on Iris's targets for a pass that draws into the main color target.
	 *
	 * @return null when no shader pack overrides this pass
	 */
	public static @Nullable WorldRenderPass open(Supplier<String> label, GpuTextureView colorTexture, @Nullable GpuTextureView depthTexture) {
		var pipeline = Iris.getPipelineManager().getPipelineNullable();

		if (!(pipeline instanceof IrisRenderingPipeline iris) || !iris.shouldOverrideShaders() || ImmediateState.bypass || ImmediateState.temporarilyIgnorePass) {
			return null;
		}

		if (colorTexture.texture() != Minecraft.getInstance().getMainRenderTarget().getColorTexture()) {
			return null;
		}

		var phase = iris.getWorldTargetPhase();
		var framebuffer = iris.getWorldTargets().getFramebuffer(phase);
		var colors = framebuffer.getColorViews();
		var depth = phase == WorldRenderTargets.Phase.SHADOW ? framebuffer.getDepthView() : depthTexture;
		var size = colors.isEmpty() ? framebuffer.getDepthView() : colors.getFirst();
		var area = new RenderArea(0, 0, size.getWidth(0), size.getHeight(0));
		var builder = RenderPassDescriptor.create(label).withRenderArea(area);

		for (var color : colors) {
			builder.withColorAttachment(color, Optional.empty());
		}

		if (depth != null) {
			builder.withDepthAttachment(depth, OptionalDouble.empty());
		}

		return new WorldRenderPass(iris, Iris.getRenderBackend().createRenderPass(builder), area, depth, phase);
	}

	@Override
	public void setPipeline(RenderPipeline source) {
		this.constantsPushed = false;

		// Overrides may have been selected in a different pass or rendering context.
		var key = IrisPipelines.getPipeline(this.iris, source, this.phase);
		var shader = key == null ? null : this.iris.getShaderMap().getShader(key);
		if (shader == null) {
			this.pipeline = null;
			if (UNMAPPED_PIPELINES.add(this.phase + "/" + source.getLocation())) {
				Iris.logger.warn("Skipping {} draw: no Iris shader mapping for pipeline {}", this.phase, source.getLocation());
			}
			return;
		}

		var override = shader.override(source, IrisVertexFormats.getExtendedFormats(source));
		this.pipeline = override;
		var next = this.iris.getWorldTargets().getAttachmentPlan(this.phase, override.shader().getName());

		if (next != this.attachmentPlan) {
			var colors = this.iris.getWorldTargets().getFramebuffer(this.phase, override.shader().getName()).getColorViews();

			for (var color : colors) {
				if (color.getWidth(0) != this.area.width() || color.getHeight(0) != this.area.height()) {
					throw new IllegalArgumentException("colortexs with non-matching dimensions...");
				}
			}

			this.commands.setAttachments(colors, this.depth, this.area);
			this.attachmentPlan = next;
		}
	}

	@Override
	public void bindTexture(String name, GpuTextureView textureView, GpuSampler sampler) {
		if (textureView == null && sampler == null) {
			this.uniforms.remove(name);
		} else {
			this.uniforms.put(name, new TextureViewAndSampler(textureView, sampler));
		}
	}

	@Override
	public void setUniform(String name, GpuBuffer value) {
		this.uniforms.put(name, value.slice());
	}

	@Override
	public void setUniform(String name, GpuBufferSlice value) {
		this.uniforms.put(name, value);
	}

	// neoforge only
	public void setViewport(int x, int y, int width, int height) {
		this.commands.setViewport(x, y, width, height);
	}

	/**
	 * Push constants for the current pipeline. 26.2's render pass API has none, so callers that write raw push
	 * constants (Sodium's region data) must route them here instead.
	 */
	public void pushConstants(ByteBuffer value) {
		if (this.pushConstants == null || this.pushConstants.capacity() < value.remaining()) {
			var replacement = MemoryUtil.memAlloc(value.remaining());
			MemoryUtil.memFree(this.pushConstants);
			this.pushConstants = replacement;
		}

		this.pushConstants.clear().order(value.order()).put(value.duplicate()).flip();
		this.constantsPushed = true;
	}

	// 1.21.11 hands this pass straight to callers, so close is the only end-of-pass signal.
	@Override
	public void close() {
		try {
			super.close();
		} finally {
			MemoryUtil.memFree(this.pushConstants);
			this.pushConstants = null;
		}
	}

	@Override
	protected boolean beforeDraw() {
		if (this.pipeline == null) {
			return false;
		}

		if (this.pipeline.isClosed()) {
			throw new IllegalStateException("somehow got here without a valid override. that's bad!");
		}

		this.resources.clear();

		for (var entry : this.uniforms.entrySet()) {
			var value = entry.getValue();

			if (value instanceof TextureViewAndSampler) {
				if (!this.pipeline.samplers().contains(entry.getKey())) {
					continue;
				}
			} else {
				var uniform = this.pipeline.uniforms().get(entry.getKey());

				if (uniform != null && uniform.type() == UniformType.TEXEL_BUFFER && value instanceof GpuBufferSlice slice) {
					value = this.commands.getTexelBufferView(slice, uniform.gpuFormat());
				}
			}

			this.resources.put(entry.getKey(), value);
		}

		var level = Minecraft.getInstance().level;
		this.pipeline.shader()
			.apply(this.renderPass, this.pipeline, this.phase, this.depth == null ? null : IrisGpuFormats.of(this.depth.texture()), this.resources,
				this.constantsPushed ? this.pushConstants : null, level == null ? 0 : level.getGameTime(),
				SystemTimeUniforms.COUNTER.getAsInt());
		return true;
	}
}
