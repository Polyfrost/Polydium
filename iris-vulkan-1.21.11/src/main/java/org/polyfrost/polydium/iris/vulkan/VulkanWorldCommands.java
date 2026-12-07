package org.polyfrost.polydium.iris.vulkan;

import org.polyfrost.polydium.vulkan.compat.GpuFormat;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import org.polyfrost.polydium.vulkan.compat.RenderArea;
import org.polyfrost.polydium.vulkan.compat.RenderPassDescriptor;
import org.polyfrost.polydium.vulkan.compat.IndexType;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.polyfrost.polydium.vulkan.compat.RenderPassBackend;
import org.polyfrost.polydium.vulkan.VulkanConst;
import org.polyfrost.polydium.vulkan.VulkanGpuBuffer;
import org.polyfrost.polydium.vulkan.VulkanRenderPass;
import org.polyfrost.polydium.vulkan.compat.GpuQueryPool;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import org.polyfrost.polydium.iris.Iris;
import org.polyfrost.polydium.iris.backend.ForwardingRenderPass;
import org.polyfrost.polydium.iris.backend.GraphicsPipeline;
import org.polyfrost.polydium.iris.backend.WorldPassCommands;
import org.polyfrost.polydium.iris.mixinterface.VulkanWorldPassAccess;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.EXTMultiDraw;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkBufferViewCreateInfo;
import org.lwjgl.vulkan.VkDrawIndexedIndirectCommand;
import org.lwjgl.vulkan.VkDrawIndirectCommand;
import org.lwjgl.vulkan.VkMultiDrawIndexedInfoEXT;
import org.lwjgl.vulkan.VkMultiDrawInfoEXT;
import org.lwjgl.vulkan.VkViewport;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

import static org.polyfrost.polydium.iris.vulkan.VulkanChecks.check;

public class VulkanWorldCommands extends ForwardingRenderPass implements WorldPassCommands {
	private final boolean owned;
	private final VulkanBindingState bindings;
	private final Object2LongMap<TexelBufferKey> texels = new Object2LongOpenHashMap<>();
	private RenderPassDescriptor descriptor;
	private VulkanGraphicsShader.Pipeline pipeline;
	private int indexSize = 4;

	public VulkanWorldCommands(RenderPassDescriptor descriptor) {
		this(((VulkanWorldPassAccess) VulkanCommandBridge.encoder()).iris$createRenderPass(descriptor), true);
		this.descriptor = descriptor;
	}

	public VulkanWorldCommands(RenderPassBackend pass, boolean owned) {
		super(pass);
		this.owned = owned;
		this.bindings = owned ? new VulkanBindingState() : null;
		((VulkanWorldPassAccess) VulkanCommandBridge.encoder()).iris$setWorldPass(this);
	}

	public boolean isOwned() {
		return this.owned;
	}

	@Override
	public void setViewport(int x, int y, int width, int height) {
		try (var stack = MemoryStack.stackPush()) {
			VK10.vkCmdSetViewport(VulkanCommandBridge.commandBuffer(), 0,
				VkViewport.calloc(1, stack).x(x).y(y).width(width).height(height).minDepth(0).maxDepth(1));
		}
	}

	@Override
	public void pushConstants(ByteBuffer data) {
		this.pipeline.pushConstants(VulkanCommandBridge.commandBuffer(), data);
	}

	@Override
	public void close() {
		if (this.owned && !this.delegate.isClosed()) {
			this.delegate.close();
			this.end();
		}
	}

	// Pipelines and resources come from bindPipeline; the vanilla pass must not compile or bind its own.
	@Override
	public void setPipeline(RenderPipeline pipeline) {
	}

	@Override
	public void bindTexture(String name, GpuTextureView textureView, GpuSampler sampler) {
	}

	@Override
	public void setIndexBuffer(GpuBuffer buffer, VertexFormat.IndexType type) {
		this.indexSize = type == VertexFormat.IndexType.INT ? 4 : 2;
		super.setIndexBuffer(buffer, type);
	}

	@Override
	public void setIndexBuffer(GpuBuffer buffer, IndexType type) {
		this.indexSize = type.bytes;
		VK10.vkCmdBindIndexBuffer(VulkanCommandBridge.commandBuffer(), ((VulkanGpuBuffer) buffer).vkBuffer(), 0,
			type == IndexType.INT ? VK10.VK_INDEX_TYPE_UINT32 : VK10.VK_INDEX_TYPE_UINT16);
	}

	@Override
	public void setVertexBuffer(int index, GpuBufferSlice slice) {
		if (slice == null) {
			return;
		}

		if (slice.offset() == 0) {
			// Polydium's pass adds the immediate draw ring offset for whole buffers.
			this.delegate.setVertexBuffer(index, slice.buffer());
			return;
		}

		try (var stack = MemoryStack.stackPush()) {
			VK10.vkCmdBindVertexBuffers(VulkanCommandBridge.commandBuffer(), index, stack.longs(((VulkanGpuBuffer) slice.buffer()).vkBuffer()),
				stack.longs(slice.offset()));
		}
	}

	@Override
	public void writeTimestamp(GpuQueryPool pool, int query) {
		((VulkanRenderPass) this.delegate).writeTimestamp(pool, query);
	}

	@Override
	public void setUniform(String name, GpuBuffer value) {
	}

	@Override
	public void setUniform(String name, GpuBufferSlice value) {
	}

	@Override
	public void bindPipeline(GraphicsPipeline pipeline) {
		this.pipeline = (VulkanGraphicsShader.Pipeline) pipeline;
		this.pipeline.bind(VulkanCommandBridge.commandBuffer(), !this.owned, this.bindings);
	}

	@Override
	public void setAttachments(List<GpuTextureView> colors, GpuTextureView depth, RenderArea area) {

		try (var stack = MemoryStack.stackPush()) {
			VK10.vkCmdEndRenderPass(VulkanCommandBridge.commandBuffer());
			var builder = RenderPassDescriptor.create(this.descriptor.label()).withRenderArea(area);
			for (var color : colors) {
				builder.withColorAttachment(color, Optional.empty());
			}
			if (depth != null) {
				builder.withDepthAttachment(depth, OptionalDouble.empty());
			}
			var backend = (VulkanRenderBackend) Iris.getRenderBackend();
			this.descriptor = backend.textures.takeClears(builder);
			backend.textures.flush();
			backend.sync(VulkanSynchronization.GRAPHICS, VulkanSynchronization.GRAPHICS_READS, VulkanSynchronization.GRAPHICS_WRITES);
			backend.getRenderPassCache().begin(VulkanCommandBridge.commandBuffer(), stack, this.descriptor);
		}
	}

	@Override
	public long getTexelBufferView(GpuBufferSlice slice, GpuFormat format) {
		var key = new TexelBufferKey(((VulkanGpuBuffer) slice.buffer()).vkBuffer(), slice.offset(), slice.length(), format);

		return this.texels.computeLongIfAbsent(key, ignored -> {
			var device = VulkanCommandBridge.commandBuffer().getDevice();

			try (var stack = MemoryStack.stackPush()) {
				var result = stack.mallocLong(1);
				check(VK10.vkCreateBufferView(device,
					VkBufferViewCreateInfo.calloc(stack).sType$Default().buffer(key.buffer()).offset(key.offset()).range(key.length())
						.format(VulkanConst.toVk(format)), null, result), "create world texel buffer view");

				long view = result.get(0);
				VulkanCommandBridge.deleteWhenDone(() -> VK10.vkDestroyBufferView(device, view, null));

				return view;
			}
		});
	}

	@Override
	public void end() {
		this.texels.clear();
	}

	@Override
	public void draw(int count, int instances, int first, int firstInstance) {
		VK10.vkCmdDraw(VulkanCommandBridge.commandBuffer(), count, instances, first, firstInstance);
	}

	@Override
	public void drawIndexed(int count, int instances, int first, int offset, int firstInstance) {
		VK10.vkCmdDrawIndexed(VulkanCommandBridge.commandBuffer(), count, instances, first, offset, firstInstance);
	}

	@Override
	public void drawIndirect(GpuBufferSlice commands, int count) {
		VK10.vkCmdDrawIndirect(VulkanCommandBridge.commandBuffer(), ((VulkanGpuBuffer) commands.buffer()).vkBuffer(), commands.offset(), count,
			VkDrawIndirectCommand.SIZEOF);
	}

	@Override
	public void drawIndexedIndirect(GpuBufferSlice commands, int count) {
		VK10.vkCmdDrawIndexedIndirect(VulkanCommandBridge.commandBuffer(), ((VulkanGpuBuffer) commands.buffer()).vkBuffer(), commands.offset(), count,
			VkDrawIndexedIndirectCommand.SIZEOF);
	}

	@Override
	public void multiDraw(IntBuffer parameters, int instances, int firstInstance, int count) {
		EXTMultiDraw.nvkCmdDrawMultiEXT(VulkanCommandBridge.commandBuffer(), count, MemoryUtil.memAddress(parameters), instances, firstInstance,
			VkMultiDrawInfoEXT.SIZEOF);
	}

	@Override
	public void multiDrawIndexed(IntBuffer parameters, int instances, int firstInstance, int count) {
		EXTMultiDraw.nvkCmdDrawMultiIndexedEXT(VulkanCommandBridge.commandBuffer(), count, MemoryUtil.memAddress(parameters), instances, firstInstance,
			VkMultiDrawIndexedInfoEXT.SIZEOF, 0);
	}

	@Override
	public void multiDraw(IntBuffer first, IntBuffer counts, int count) {
		for (int i = 0; i < count; i++) {
			this.draw(counts.get(counts.position() + i), 1, first.get(first.position() + i), 0);
		}
	}

	@Override
	public void multiDrawIndexed(PointerBuffer offsets, IntBuffer counts, IntBuffer bases, int count) {
		for (int i = 0; i < count; i++) {
			this.drawIndexed(counts.get(counts.position() + i), 1, Math.toIntExact(offsets.get(offsets.position() + i) / this.indexSize),
				bases == null ? 0 : bases.get(bases.position() + i), 0);
		}
	}

	public record TexelBufferKey(long buffer, long offset, long length, GpuFormat format) {
	}
}
