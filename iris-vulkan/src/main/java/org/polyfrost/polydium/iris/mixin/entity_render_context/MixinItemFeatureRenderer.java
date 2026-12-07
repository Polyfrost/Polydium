package org.polyfrost.polydium.iris.mixin.entity_render_context;

import org.polyfrost.polydium.iris.mixinterface.ModelStorage;
import org.polyfrost.polydium.iris.uniforms.CapturedRenderingState;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemFeatureRenderer.class)
public class MixinItemFeatureRenderer {
	@Inject(method = "prepareSubmit", at = @At(value = "HEAD"))
	private void iris$set(ItemFeatureRenderer.Submit submit, boolean foil, CallbackInfo ci) {
		((ModelStorage) (Object) submit).iris$set();
	}

	@Inject(method = "prepareSubmit", at = @At("RETURN"))
	private void iris$clear(ItemFeatureRenderer.Submit submit, boolean foil, CallbackInfo ci) {
		CapturedRenderingState.INSTANCE.setCurrentRenderedItem(0);
		CapturedRenderingState.INSTANCE.setCurrentEntity(0);
		CapturedRenderingState.INSTANCE.setCurrentBlockEntity(0);
	}
}
