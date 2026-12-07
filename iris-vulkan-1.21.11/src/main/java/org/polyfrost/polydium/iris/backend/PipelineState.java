package org.polyfrost.polydium.iris.backend;

import org.polyfrost.polydium.vulkan.compat.GpuFormat;
import com.mojang.blaze3d.buffers.GpuBuffer;
import org.polyfrost.polydium.vulkan.VulkanRenderPipeline;
import org.polyfrost.polydium.vulkan.compat.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.polyfrost.polydium.iris.gl.blending.BlendMode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public record PipelineState(FramebufferDescription framebuffer, List<BlendMode> blendModes, List<Attribute> vertexAttributes, int vertexStride, RenderPipeline vanillaPipeline, boolean shadowPass, GpuBuffer zeroVertexBuffer, List<VertexFormat> vertexFormats, List<Integer> outputLocations) {
	public PipelineState(FramebufferDescription framebuffer, List<BlendMode> blendModes, List<Attribute> vertexAttributes, int vertexStride,
		RenderPipeline vanillaPipeline, boolean shadowPass, GpuBuffer zeroVertexBuffer, List<VertexFormat> vertexFormats) {
		this(framebuffer, blendModes, vertexAttributes, vertexStride, vanillaPipeline, shadowPass, zeroVertexBuffer, vertexFormats, null);
	}

	public PipelineState(FramebufferDescription framebuffer, List<BlendMode> blendModes, List<Attribute> vertexAttributes, int vertexStride,
		RenderPipeline vanillaPipeline, boolean shadowPass, GpuBuffer zeroVertexBuffer) {
		this(framebuffer, blendModes, vertexAttributes, vertexStride, vanillaPipeline, shadowPass, zeroVertexBuffer,
			vanillaPipeline == null ? List.of() : List.of(vanillaPipeline.getVertexFormat()));
	}

	public PipelineState {
		Objects.requireNonNull(framebuffer);
		blendModes = Collections.unmodifiableList(new ArrayList<>(blendModes));
		vertexAttributes = List.copyOf(vertexAttributes);
		vertexFormats = Collections.unmodifiableList(new ArrayList<>(vertexFormats));
		outputLocations = outputLocations == null ? null : List.copyOf(outputLocations);

		if (framebuffer.colorAttachmentCount() != blendModes.size()) {
			throw new IllegalArgumentException("color attachments and blend states differ");
		}
	}

	// 1.21.11 has no reverse-Z, so vanilla depth tests already match Iris's shadow projection.
	public static DepthStencilState depthState(RenderPipeline pipeline, boolean hasDepth) {
		return pipeline == null || !hasDepth ? null : VulkanRenderPipeline.depthState(pipeline);
	}

	public static boolean cull(RenderPipeline pipeline, boolean shadow) {
		return pipeline != null && pipeline.isCull() && !shadow;
	}

	public static int colorMask(RenderPipeline pipeline, boolean written) {
		if (!written) {
			return 0;
		}

		return pipeline == null ? 15 : VulkanRenderPipeline.colorState(pipeline).writeMask() & 15;
	}

	public static boolean isInteger(GpuFormat format) {
		return format == GpuFormat.RGB10A2_UINT || switch (format.componentType()) {
			case UINT_8, SINT_8, UINT_16, SINT_16, UINT_32, SINT_32 -> true;
			default -> false;
		};
	}

	public GpuFormat[] colorFormats() {
		return this.framebuffer.colorFormats();
	}

	public int colorAttachmentCount() {
		return this.framebuffer.colorAttachmentCount();
	}

	public GpuFormat depthFormat() {
		return this.framebuffer.depthFormat();
	}

	public DepthStencilState depthState() {
		return depthState(this.vanillaPipeline, this.depthFormat() != null);
	}

	public record Attribute(int location, int binding, GpuFormat format, int offset, String name) {
		public Attribute(int location, GpuFormat format, int offset) {
			this(location, 0, format, offset, null);
		}
	}
}
