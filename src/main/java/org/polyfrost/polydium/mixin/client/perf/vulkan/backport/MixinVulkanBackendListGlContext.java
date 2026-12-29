package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.glfw.GLFW;
import org.polyfrost.lint.annotations.AllowInjector;
import org.polyfrost.polydium.early.GlRedirect;
import org.polyfrost.polydium.vulkan.VulkanActive;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Pretends that the window has a current OpenGL context while the translation layer handles OpenGL calls, as mods check that.
 */
@Mixin(value = GLFW.class, remap = false)
public class MixinVulkanBackendListGlContext {
    @AllowInjector.CancellableInject(reason = "GLFW knows of no context")
    @Inject(method = "glfwGetCurrentContext", at = @At("HEAD"), cancellable = true)
    private static void polydium$translatedContext(CallbackInfoReturnable<Long> cir) {
        if (GlRedirect.active && RenderSystem.isOnRenderThread()) cir.setReturnValue(VulkanActive.window);
    }

    @AllowInjector.CancellableInject(reason = "GLFW reports an error for a window without a context")
    @Inject(method = "glfwMakeContextCurrent", at = @At("HEAD"), cancellable = true)
    private static void polydium$keepContext(long window, CallbackInfo ci) {
        if (GlRedirect.active && window == VulkanActive.window) ci.cancel();
    }
}
