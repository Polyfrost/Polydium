package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import org.polyfrost.polydium.vulkan.VulkanActive;
import org.spongepowered.asm.mixin.Mixin;
import org.polyfrost.lint.annotations.AllowInjector;

@Mixin(GlStateManager.class)
public class MixinVulkanBackendListGlState {

    @AllowInjector.OriginalCall(reason = "The Vulkan backend has no OpenGL context, so no hook in here may run")
    @WrapMethod(method = {
            "_enableBlend", "_disableBlend", "_enableDepthTest", "_disableDepthTest",
            "_enableCull", "_disableCull", "_enableScissorTest", "_disableScissorTest"
    })
    private static void polydium$skipOnVulkan(Operation<Void> original) {
        if (!VulkanActive.active) original.call();
    }

    @AllowInjector.OriginalCall(reason = "The Vulkan backend has no OpenGL context, so no hook in here may run")
    @WrapMethod(method = "_depthMask")
    private static void polydium$skipOnVulkan(boolean mask, Operation<Void> original) {
        if (!VulkanActive.active) original.call(mask);
    }

    @AllowInjector.OriginalCall(reason = "The Vulkan backend has no OpenGL context, so no hook in here may run")
    @WrapMethod(method = {"_blendFuncSeparate", "_scissorBox"})
    private static void polydium$skipOnVulkan(int a, int b, int c, int d, Operation<Void> original) {
        if (!VulkanActive.active) original.call(a, b, c, d);
    }

    //? if >= 26.1 {
    @AllowInjector.OriginalCall(reason = "The Vulkan backend has no OpenGL context, so no hook in here may run")
    @WrapMethod(method = "_colorMask")
    private static void polydium$skipOnVulkan(int writeMask, Operation<Void> original) {
        if (!VulkanActive.active) original.call(writeMask);
    }
    //?} else {
    /*@AllowInjector.OriginalCall(reason = "The Vulkan backend has no OpenGL context, so no hook in here may run")
    @WrapMethod(method = "_colorMask")
    private static void polydium$skipOnVulkan(boolean red, boolean green, boolean blue, boolean alpha, Operation<Void> original) {
        if (!VulkanActive.active) original.call(red, green, blue, alpha);
    }
    *///?}
}
