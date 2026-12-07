package org.polyfrost.polydium.iris.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import org.polyfrost.polydium.iris.Iris;
import org.polyfrost.polydium.iris.gl.GLDebug;
import org.polyfrost.polydium.iris.gl.IrisRenderSystem;
import org.polyfrost.polydium.iris.samplers.IrisSamplers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderSystem.class)
public class MixinRenderSystem {
	@Inject(method = "initRenderer", at = @At("RETURN"), remap = false)
	private static void iris$onRendererInit(CallbackInfo ci) {
		Iris.initializeRenderBackend();
		GLDebug.reloadDebugState();
		Iris.duringRenderSystemInit();
		IrisRenderSystem.initRenderer();
		IrisSamplers.initRenderer();
		Iris.onRenderSystemInit();
	}
}
