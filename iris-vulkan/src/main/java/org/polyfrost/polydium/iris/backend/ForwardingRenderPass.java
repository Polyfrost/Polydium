package org.polyfrost.polydium.iris.backend;

import com.mojang.blaze3d.IndexType;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.GpuQueryPool;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderPassBackend;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.lwjgl.PointerBuffer;

import java.nio.IntBuffer;
import java.util.Collection;
import java.util.function.Supplier;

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
	public void setVertexBuffer(int index, GpuBufferSlice slice) {
		this.delegate.setVertexBuffer(index, slice);
	}

	@Override
	public void setIndexBuffer(GpuBuffer buffer, IndexType type) {
		this.delegate.setIndexBuffer(buffer, type);
	}

	@Override
	public void writeTimestamp(GpuQueryPool pool, int query) {
		this.delegate.writeTimestamp(pool, query);
	}

	@Override
	public void draw(int count, int instances, int first, int firstInstance) {
		if (this.beforeDraw()) {
			this.delegate.draw(count, instances, first, firstInstance);
		}
	}

	@Override
	public void drawIndexed(int count, int instances, int first, int offset, int firstInstance) {
		if (this.beforeDraw()) {
			this.delegate.drawIndexed(count, instances, first, offset, firstInstance);
		}
	}

	// Same loop as VulkanRenderPass, routed through this pass so per-draw uniforms reach beforeDraw.
	@Override
	public <T> void drawMultipleIndexed(Collection<RenderPass.Draw<T>> draws, GpuBuffer defaultIndexBuffer, IndexType defaultIndexType,
		Collection<String> dynamicUniforms, T uniformArgument) {
		for (var draw : draws) {
			var uploader = draw.uniformUploaderConsumer();
			if (uploader != null) {
				uploader.accept(uniformArgument, this::setUniform);
			}

			this.setIndexBuffer(draw.indexBuffer() == null ? defaultIndexBuffer : draw.indexBuffer(),
				draw.indexType() == null ? defaultIndexType : draw.indexType());
			this.setVertexBuffer(draw.slot(), draw.vertexBuffer().slice());
			this.drawIndexed(draw.indexCount(), 1, draw.firstIndex(), draw.baseVertex(), 0);
		}
	}

	@Override
	public void drawIndirect(GpuBufferSlice commands, int count) {
		if (this.beforeDraw()) {
			this.delegate.drawIndirect(commands, count);
		}
	}

	@Override
	public void drawIndexedIndirect(GpuBufferSlice commands, int count) {
		if (this.beforeDraw()) {
			this.delegate.drawIndexedIndirect(commands, count);
		}
	}

	@Override
	public void multiDraw(IntBuffer commands, int instances, int firstInstance, int count) {
		if (this.beforeDraw()) {
			this.delegate.multiDraw(commands, instances, firstInstance, count);
		}
	}

	@Override
	public void multiDrawIndexed(IntBuffer commands, int instances, int firstInstance, int count) {
		if (this.beforeDraw()) {
			this.delegate.multiDrawIndexed(commands, instances, firstInstance, count);
		}
	}

	@Override
	public void multiDraw(IntBuffer first, IntBuffer counts, int count) {
		if (this.beforeDraw()) {
			this.delegate.multiDraw(first, counts, count);
		}
	}

	@Override
	public void multiDrawIndexed(PointerBuffer offsets, IntBuffer counts, IntBuffer bases, int count) {
		if (this.beforeDraw()) {
			this.delegate.multiDrawIndexed(offsets, counts, bases, count);
		}
	}
}
