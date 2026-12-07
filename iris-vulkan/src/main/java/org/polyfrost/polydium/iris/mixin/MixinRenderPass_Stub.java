package org.polyfrost.polydium.iris.mixin;

import com.mojang.blaze3d.systems.RenderPassBackend;
import org.polyfrost.polydium.iris.mixinterface.CustomPass;
import org.polyfrost.polydium.iris.mixinterface.RenderPassInterface;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(RenderPassBackend.class)
public interface MixinRenderPass_Stub extends RenderPassInterface {

	@Override
	default void iris$setCustomPass(CustomPass pass) {
		throw new UnsupportedOperationException();
	}

	@Override
	default CustomPass iris$getCustomPass() {
		throw new UnsupportedOperationException();
	}
}
