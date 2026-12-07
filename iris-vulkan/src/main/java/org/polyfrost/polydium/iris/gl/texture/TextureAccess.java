package org.polyfrost.polydium.iris.gl.texture;

import com.mojang.blaze3d.textures.GpuTextureView;
import org.polyfrost.polydium.iris.gl.sampler.GlSampler;
import org.polyfrost.polydium.iris.gl.sampler.SamplerHolder;

import java.util.function.IntSupplier;

public interface TextureAccess {
	TextureType getType();

	default GpuTextureView getTextureView() {
		throw new UnsupportedOperationException("texture has not been ported to Vulkan: " + this.getClass().getSimpleName());
	}

	default SamplerHolder.TextureBinding samplerBinding() {
		return new SamplerHolder.TextureBinding(this, this::getTextureView, this::getSampling);
	}

	IntSupplier getTextureId();

	GlSampler getSampling();
}
