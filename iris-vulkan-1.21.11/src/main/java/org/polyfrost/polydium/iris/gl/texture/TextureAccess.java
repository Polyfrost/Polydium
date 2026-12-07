package org.polyfrost.polydium.iris.gl.texture;

import com.mojang.blaze3d.textures.GpuTextureView;
import org.polyfrost.polydium.iris.gl.sampler.GlSampler;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.polyfrost.polydium.iris.gl.sampler.SamplerHolder;

import java.util.function.IntSupplier;

public interface TextureAccess {
	TextureType getType();

	default GpuTextureView getTextureView() {
		// 1.21.11 is obfuscated: AbstractTexture.getTextureView is renamed at runtime, so it no longer implements this method
		if (this instanceof AbstractTexture texture) {
			return texture.getTextureView();
		}
		throw new UnsupportedOperationException("texture has not been ported to Vulkan: " + this.getClass().getSimpleName());
	}

	default SamplerHolder.TextureBinding samplerBinding() {
		return new SamplerHolder.TextureBinding(this, this::getTextureView, this::getSampling);
	}

	IntSupplier getTextureId();

	GlSampler getSampling();
}
