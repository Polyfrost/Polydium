package org.polyfrost.polydium.iris.backend;

import org.polyfrost.polydium.vulkan.compat.GpuFormat;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import org.polyfrost.polydium.vulkan.compat.RenderArea;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.polyfrost.polydium.vulkan.compat.RenderPassBackend;

import java.util.List;

public interface WorldPassCommands extends RenderPassBackend, IrisRenderPass {
	void end();

	public long getTexelBufferView(GpuBufferSlice slice, GpuFormat format);

	public void setAttachments(List<GpuTextureView> colors, GpuTextureView depth, RenderArea area);
}
