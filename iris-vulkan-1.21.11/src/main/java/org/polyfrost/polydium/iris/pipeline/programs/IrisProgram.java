package org.polyfrost.polydium.iris.pipeline.programs;

import org.polyfrost.polydium.vulkan.compat.BindGroupLayout;

import java.util.List;

public interface IrisProgram {
	void iris$setupState(List<BindGroupLayout.UniformDescription> samplers);

	void iris$clearState();

	int iris$getBlockIndex(int program, CharSequence uniformBlockName);

	boolean iris$isSetUp();
}
