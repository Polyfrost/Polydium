package org.polyfrost.polydium.iris.backend;

import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;

public record TextureViewAndSampler(GpuTextureView view, GpuSampler sampler) {
}
