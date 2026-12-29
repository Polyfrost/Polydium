package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

//? if < 26.2 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import org.polyfrost.polydium.vulkan.VulkanDevice;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if < 26.1 {
/^import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.shaders.GpuDebugOptions;
import com.mojang.renderpearl.api.pipeline.ShaderSource;
import com.mojang.renderpearl.backend.opengl.GlDevice;
import org.polyfrost.polydium.vulkan.VulkanActive;
^///?}

@Mixin(RenderSystem.class)
public class MixinVulkanBackendListRenderSystem {
    //? if < 26.1 {
    /^// the mixin plugin makes GlDevice the superclass of the Vulkan device
    @WrapOperation(method = "initRenderer", at = @At(value = "NEW", target = "(JIZLcom/mojang/blaze3d/shaders/ShaderSource;Z)Lcom/mojang/blaze3d/opengl/GlDevice;"))
    private static GlDevice polydium$vulkanDevice(long window, int debugVerbosity, boolean synchronousLogs, ShaderSource defaultShaderSource,
                                                  boolean renderDebugLabels, Operation<GlDevice> original) {
        if (VulkanActive.backend == null)
            return original.call(window, debugVerbosity, synchronousLogs, defaultShaderSource, renderDebugLabels);
        return (GlDevice) VulkanActive.backend.createDevice(window, defaultShaderSource, new GpuDebugOptions(debugVerbosity, synchronousLogs, renderDebugLabels));
    }

    // input handlers can render a nested frame (e.g. setScreenAndShow), which can't acquire the surface while this frame still holds it
    // events are still polled right after presenting, matching where 26.1+ polls them
    @WrapWithCondition(method = "flipFrame", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;pollEvents()V", ordinal = 0))
    private static boolean polydium$pollAfterPresent() {
        return VulkanDevice.active == null;
    }

    @WrapOperation(method = "flipFrame", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwSwapBuffers(J)V", remap = false))
    private static void polydium$present(long window, Operation<Void> original) {
        if (VulkanDevice.active != null) {
            VulkanDevice.active.presentFrame();
        } else {
            original.call(window);
        }
    }
    ^///?}

    @Inject(method = "flipFrame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/DynamicUniforms;reset()V"))
    private static void polydium$submitSkippedPresent(CallbackInfo ci) {
        if (VulkanDevice.active != null)
            VulkanDevice.active.finishFrame();
    }
}
*///?}
