package org.polyfrost.polydium.iris.backend;

import org.polyfrost.polydium.vulkan.compat.IndexType;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import org.polyfrost.polydium.vulkan.compat.GpuQueryPool;
import com.mojang.blaze3d.systems.RenderPass;
import org.polyfrost.polydium.vulkan.compat.RenderPassBackend;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.lwjgl.PointerBuffer;

import java.nio.IntBuffer;
import java.util.Collection;
import java.util.function.Supplier;

/**
 * Implements Polydium's {@link RenderPassBackend} (vanilla's {@link RenderPass} on 1.21.11) and keeps 26.2's wider draw API (slices, instancing, indirect and multi draws)
 * as plain methods. Those forward to a {@link ForwardingRenderPass} delegate; a subclass wrapping a backend pass directly
 * must override them.
 */
public abstract class ForwardingRenderPass implements RenderPassBackend {
	protected final RenderPassBackend delegate;

	protected ForwardingRenderPass(RenderPassBackend delegate) {
		this.delegate = delegate;
	}

	/**
	 * @return false to drop the draw
	 */
	protected boolean beforeDraw() {
		return true;
	}

	private ForwardingRenderPass forward() {
		return (ForwardingRenderPass) this.delegate;
	}

	@Override
	public void pushDebugGroup(Supplier<String> label) {
		this.delegate.pushDebugGroup(label);
	}

	@Override
	public void popDebugGroup() {
		this.delegate.popDebugGroup();
	}

	@Override
	public void setPipeline(RenderPipeline pipeline) {
		this.delegate.setPipeline(pipeline);
	}

	@Override
	public void bindTexture(String name, GpuTextureView textureView, GpuSampler sampler) {
		this.delegate.bindTexture(name, textureView, sampler);
	}

	@Override
	public void setUniform(String name, GpuBuffer value) {
		this.delegate.setUniform(name, value);
	}

	@Override
	public void setUniform(String name, GpuBufferSlice value) {
		this.delegate.setUniform(name, value);
	}

	@Override
	public void enableScissor(int x, int y, int w, int h) {
		this.delegate.enableScissor(x, y, w, h);
	}

	@Override
	public void disableScissor() {
		this.delegate.disableScissor();
	}

	@Override
	public void setVertexBuffer(int slot, GpuBuffer buffer) {
		this.delegate.setVertexBuffer(slot, buffer);
	}

	@Override
	public void setIndexBuffer(GpuBuffer buffer, VertexFormat.IndexType type) {
		this.delegate.setIndexBuffer(buffer, type);
	}

	@Override
	public void drawIndexed(int baseVertex, int firstIndex, int indexCount, int instanceCount) {
		this.drawIndexed(indexCount, instanceCount, firstIndex, baseVertex, 0);
	}

	@Override
	public void draw(int firstVertex, int vertexCount) {
		this.draw(vertexCount, 1, firstVertex, 0);
	}

	@Override
	public boolean isClosed() {
		return this.delegate.isClosed();
	}

	@Override
	public void close() {
		this.delegate.close();
	}

	public void setVertexBuffer(int index, GpuBufferSlice slice) {
		this.forward().setVertexBuffer(index, slice);
	}

	public void setIndexBuffer(GpuBuffer buffer, IndexType type) {
		this.forward().setIndexBuffer(buffer, type);
	}

	public void writeTimestamp(GpuQueryPool pool, int query) {
		this.forward().writeTimestamp(pool, query);
	}

	public void draw(int count, int instances, int first, int firstInstance) {
		if (this.beforeDraw()) {
			this.forward().draw(count, instances, first, firstInstance);
		}
	}

	public void drawIndexed(int count, int instances, int first, int offset, int firstInstance) {
		if (this.beforeDraw()) {
			this.forward().drawIndexed(count, instances, first, offset, firstInstance);
		}
	}

	// Same loop as VulkanRenderPass, routed through this pass so per-draw uniforms reach beforeDraw.
	@Override
	public <T> void drawMultipleIndexed(Collection<RenderPass.Draw<T>> draws, GpuBuffer defaultIndexBuffer,
		VertexFormat.IndexType defaultIndexType, Collection<String> dynamicUniforms, T uniformArgument) {
		for (var draw : draws) {
			var uploader = draw.uniformUploaderConsumer();
			if (uploader != null) {
				uploader.accept(uniformArgument, this::setUniform);
			}

			this.setIndexBuffer(draw.indexBuffer() == null ? defaultIndexBuffer : draw.indexBuffer(),
				draw.indexType() == null ? defaultIndexType : draw.indexType());
			this.setVertexBuffer(draw.slot(), draw.vertexBuffer());
			this.drawIndexed(draw.indexCount(), 1, draw.firstIndex(), 0, 0);
		}
	}

	public void drawIndirect(GpuBufferSlice commands, int count) {
		if (this.beforeDraw()) {
			this.forward().drawIndirect(commands, count);
		}
	}

	public void drawIndexedIndirect(GpuBufferSlice commands, int count) {
		if (this.beforeDraw()) {
			this.forward().drawIndexedIndirect(commands, count);
		}
	}

	public void multiDraw(IntBuffer commands, int instances, int firstInstance, int count) {
		if (this.beforeDraw()) {
			this.forward().multiDraw(commands, instances, firstInstance, count);
		}
	}

	public void multiDrawIndexed(IntBuffer commands, int instances, int firstInstance, int count) {
		if (this.beforeDraw()) {
			this.forward().multiDrawIndexed(commands, instances, firstInstance, count);
		}
	}

	public void multiDraw(IntBuffer first, IntBuffer counts, int count) {
		if (this.beforeDraw()) {
			this.forward().multiDraw(first, counts, count);
		}
	}

	public void multiDrawIndexed(PointerBuffer offsets, IntBuffer counts, IntBuffer bases, int count) {
		if (this.beforeDraw()) {
			this.forward().multiDrawIndexed(offsets, counts, bases, count);
		}
	}
}
