package org.polyfrost.polydium.iris.gl.image;

import com.mojang.blaze3d.textures.GpuTextureView;
import org.polyfrost.polydium.iris.backend.IrisImage;
import org.polyfrost.polydium.iris.gl.texture.InternalTextureFormat;

import java.util.function.Supplier;

public interface ImageHolder {
	boolean hasImage(String name);

	void addTextureImage(Supplier<GpuTextureView> texture, InternalTextureFormat format, String name);

	void addImage(Supplier<IrisImage> image, InternalTextureFormat format, String name);
}
