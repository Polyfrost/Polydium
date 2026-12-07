package org.polyfrost.polydium.iris.pipeline;

import org.polyfrost.polydium.iris.pipeline.programs.ShaderMap;
import org.polyfrost.polydium.iris.uniforms.FrameUpdateNotifier;

public interface ShaderRenderingPipeline extends WorldRenderingPipeline {
	ShaderMap getShaderMap();

	FrameUpdateNotifier getFrameUpdateNotifier();

	boolean shouldOverrideShaders();
}
