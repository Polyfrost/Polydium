package org.polyfrost.polydium.iris.mixin;

import com.mojang.blaze3d.textures.GpuTexture;
import org.polyfrost.polydium.iris.mixinterface.GpuTextureInterface;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GpuTexture.class)
public interface MixinGpuTexture3 extends GpuTextureInterface {

}
