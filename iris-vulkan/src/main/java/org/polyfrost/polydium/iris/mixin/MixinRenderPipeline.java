package org.polyfrost.polydium.iris.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.polyfrost.polydium.iris.Iris;
import org.polyfrost.polydium.iris.vertices.ImmediateState;
import org.polyfrost.polydium.iris.vertices.IrisVertexFormats;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderPipeline.class)
public class MixinRenderPipeline {
	@Inject(method = "getVertexFormatBinding", at = @At("RETURN"), cancellable = true)
	private void iris$change(CallbackInfoReturnable<VertexFormat> cir) {
		if (Iris.isPackInUseQuick() && Thread.currentThread().getName()
			.contains("Render") && ImmediateState.isRenderingLevel && !ImmediateState.skipExtension.get()) {
			cir.setReturnValue(IrisVertexFormats.extend((RenderPipeline) (Object) this, cir.getReturnValue()));
		}
	}

	@Inject(method = "getVertexFormatBindings", at = @At("RETURN"), cancellable = true)
	private void iris$change2(CallbackInfoReturnable<VertexFormat[]> cir) {
		if (Iris.isPackInUseQuick() && Thread.currentThread().getName()
			.contains("Render") && ImmediateState.isRenderingLevel && !ImmediateState.skipExtension.get()) {
			VertexFormat[] formats = cir.getReturnValue();
			VertexFormat extended = IrisVertexFormats.extend((RenderPipeline) (Object) this, formats[0]);
			if (extended != formats[0]) {
				formats = formats.clone();
				formats[0] = extended;
				cir.setReturnValue(formats);
			}
		}
	}
}
