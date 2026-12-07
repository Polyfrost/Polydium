package org.polyfrost.polydium.iris.mixin;

import com.mojang.blaze3d.textures.GpuTexture;
import org.polyfrost.polydium.iris.mixinterface.GpuTextureInterface;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GpuTexture.class)
public abstract class MixinGpuTexture2 implements GpuTextureInterface {
	@Override
	public int iris$getGlId() {
		throw new AssertionError("Why.");
	}

	@Override
	public void iris$markMipmapNonLinear() {
		throw new AssertionError("Why.");
	}
}
