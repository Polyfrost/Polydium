package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

//? if < 26.2 {
/*import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import org.polyfrost.polydium.vulkan.VulkanDevice;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if < 26.1 {
/^import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.shaders.GpuDebugOptions;
import com.mojang.renderpearl.api.pipeline.ShaderSource;
import com.mojang.blaze3d.systems.SamplerCache;
import net.minecraft.client.renderer.DynamicUniforms;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.vulkan.VulkanActive;
import org.spongepowered.asm.mixin.Shadow;
^///?}

@Mixin(RenderSystem.class)
public class MixinVulkanBackendListRenderSystem {
    //? if < 26.1 {
    /^@Shadow private static @Nullable GpuDevice DEVICE;
    @Shadow private static String apiDescription;
    @Shadow private static @Nullable DynamicUniforms dynamicUniforms;
    @Shadow private static SamplerCache samplerCache;

    @WrapMethod(method = "initRenderer")
    private static void polydium$vulkanDevice(long window, int debugVerbosity, boolean synchronousLogs, ShaderSource defaultShaderSource,
                                              boolean renderDebugLabels, Operation<Void> original) {
        if (VulkanActive.backend == null) {
            original.call(window, debugVerbosity, synchronousLogs, defaultShaderSource, renderDebugLabels);
            return;
        }

        DEVICE = VulkanActive.backend.createDevice(window, defaultShaderSource, new GpuDebugOptions(debugVerbosity, synchronousLogs, renderDebugLabels));
        apiDescription = DEVICE.getImplementationInformation();
        dynamicUniforms = new DynamicUniforms();
        samplerCache.initialize();
    }

    // input handlers can render a nested frame (e.g. setScreenAndShow), which can't acquire the surface while this frame still holds it
    // events are still polled right after presenting, matching where 26.1+ polls them
    @WrapWithCondition(method = "flipFrame", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;pollEvents()V", ordinal = 0))
    private static boolean polydium$pollAfterPresent() {
        return VulkanDevice.active == null;
    }
    ^///?}

    @Inject(method = "flipFrame", at = @At(value = "INVOKE", target = /^? if >= 26.1 {^/"Lcom/mojang/renderpearl/api/device/GpuDevice;presentFrame()V"/^?} else {^//^"Lorg/lwjgl/glfw/GLFW;glfwSwapBuffers(J)V", remap = false^//^?}^/))
    private static void polydium$present(CallbackInfo ci) {
        if (VulkanDevice.active != null)
            VulkanDevice.active.presentFrame();
    }

    @WrapWithCondition(method = "flipFrame", at = @At(value = "INVOKE", target = /^? if >= 26.1 {^/"Lcom/mojang/renderpearl/api/device/GpuDevice;presentFrame()V"/^?} else {^//^"Lorg/lwjgl/glfw/GLFW;glfwSwapBuffers(J)V", remap = false^//^?}^/))
    private static boolean polydium$skipGlPresent(/^? if >= 26.1 {^/GpuDevice device/^?} else {^//^long window^//^?}^/) {
        return VulkanDevice.active == null;
    }
}
*///?}
