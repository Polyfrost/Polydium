package org.polyfrost.polydium.iris.backend;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderPass.RenderArea;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.systems.RenderPassBackend;

import java.util.List;

public interface WorldPassCommands extends RenderPassBackend, IrisRenderPass {
	void end();

	public long getTexelBufferView(GpuBufferSlice slice, GpuFormat format);

	public void setAttachments(List<GpuTextureView> colors, GpuTextureView depth, RenderArea area);
}
