package org.polyfrost.polydium.iris.mixin;

import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.iris.Iris;
import org.polyfrost.polydium.iris.gl.GLDebug;
import org.polyfrost.polydium.iris.gl.IrisRenderSystem;
import org.polyfrost.polydium.iris.samplers.IrisSamplers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Hooks the call site: Polydium's Vulkan backport replaces the initRenderer body, so injections inside it never run.
@Mixin(Minecraft.class)
public class MixinRenderSystem {
	@Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;initRenderer", shift = At.Shift.AFTER))
	private void iris$onRendererInit(CallbackInfo ci) {
		Iris.initializeRenderBackend();
		GLDebug.reloadDebugState();
		Iris.duringRenderSystemInit();
		IrisRenderSystem.initRenderer();
		IrisSamplers.initRenderer();
		Iris.onRenderSystemInit();
	}
}
