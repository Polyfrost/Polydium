package org.polyfrost.polydium.iris.backend;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import org.polyfrost.polydium.iris.samplers.ProgramSamplers;

public interface PackResources extends AutoCloseable {
	public void beginFrame(GpuBufferSlice frameUniforms);

	public default void register(ProgramSamplers resources) {
	}

	@Override
	public void close();
}
