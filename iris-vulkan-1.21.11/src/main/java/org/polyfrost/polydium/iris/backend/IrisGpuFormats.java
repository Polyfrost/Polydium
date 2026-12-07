package org.polyfrost.polydium.iris.backend;

import com.mojang.blaze3d.textures.GpuTexture;
import org.polyfrost.polydium.vulkan.VulkanConst;
import org.polyfrost.polydium.vulkan.VulkanDevice;
import org.polyfrost.polydium.vulkan.VulkanGpuTexture;
import org.polyfrost.polydium.vulkan.compat.GpuFormat;

public class IrisGpuFormats {
	// NeoForge is garbage and I'm not actually allowed to add this to the source as of 26.3.
	public static final GpuFormat RGB565_UNORM = GpuFormat.valueOf("IRIS_RGB565_UNORM");
	public static final GpuFormat RGB5A1_UNORM = GpuFormat.valueOf("IRIS_RGB5A1_UNORM");
	public static final GpuFormat RGBA4_UNORM = GpuFormat.valueOf("IRIS_RGBA4_UNORM");
	public static final GpuFormat RGB9E5_FLOAT = GpuFormat.valueOf("IRIS_RGB9E5_FLOAT");

	/**
	 * Vanilla's {@link GpuTexture#getFormat()} is a {@code TextureFormat}; the Vulkan image format lives on Polydium's texture.
	 */
	public static GpuFormat of(GpuTexture texture) {
		return texture instanceof VulkanGpuTexture vulkan ? vulkan.gpuFormat() : VulkanConst.toGpuFormat(texture.getFormat());
	}

	/**
	 * Vanilla's {@code GpuDevice} only takes a {@code TextureFormat}, which cannot name most render target formats.
	 */
	public static GpuTexture createTexture(String label, @GpuTexture.Usage int usage, GpuFormat format, int width, int height,
		int depthOrLayers, int mipLevels) {
		return VulkanDevice.active.createTexture(() -> label, usage, format, width, height, depthOrLayers, mipLevels);
	}
}
