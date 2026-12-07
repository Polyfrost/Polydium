package org.polyfrost.polydium.iris.targets.backed;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import org.polyfrost.polydium.iris.gl.sampler.GlSampler;
import org.polyfrost.polydium.iris.gl.texture.TextureAccess;
import org.polyfrost.polydium.iris.gl.texture.TextureType;
import net.minecraft.client.renderer.texture.DynamicTexture;

import java.util.Objects;
import java.util.Random;
import java.util.function.IntSupplier;

public class NativeImageBackedNoiseTexture extends DynamicTexture implements TextureAccess {
	public NativeImageBackedNoiseTexture(int size) {
		super(() -> "Noise / " + size, create(size));
	}

	private static NativeImage create(int size) {
		NativeImage image = new NativeImage(NativeImage.Format.RGBA, size, size, false);
		Random random = new Random(0);

		for (int x = 0; x < size; x++) {
			for (int y = 0; y < size; y++) {
				int color = random.nextInt() | (255 << 24);

				image.setPixel(x, y, color);
			}
		}

		return image;
	}

	@Override
	public void upload() {
		NativeImage image = Objects.requireNonNull(getPixels());

		RenderSystem.getDevice().createCommandEncoder().writeToTexture(this.texture, image);
	}

	@Override
	public TextureType getType() {
		return TextureType.TEXTURE_2D;
	}

	@Override
	public IntSupplier getTextureId() {
		return this.getTexture()::iris$getGlId;
	}

	@Override
	public GlSampler getSampling() {
		return GlSampler.LINEAR_REPEAT;
	}
}
