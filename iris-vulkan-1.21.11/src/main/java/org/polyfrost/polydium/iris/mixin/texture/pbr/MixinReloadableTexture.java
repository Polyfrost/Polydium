package org.polyfrost.polydium.iris.mixin.texture.pbr;

import com.mojang.blaze3d.platform.NativeImage;
import org.polyfrost.polydium.iris.mixinterface.AbstractTextureExtended;
import org.polyfrost.polydium.iris.pathways.SkinRenderType.Transparency;
import org.polyfrost.polydium.iris.pbr.TextureTracker;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ReloadableTexture.class)
public class MixinReloadableTexture extends AbstractTexture {
	@Inject(method = "doLoad", at = @At("RETURN"))
	private void iris$onDoLoad(NativeImage nativeImage, CallbackInfo ci) {
		((AbstractTextureExtended) this).iris$setTransparency(Transparency.of(nativeImage));
		TextureTracker.INSTANCE.trackTexture(this.texture, this);
	}
}
