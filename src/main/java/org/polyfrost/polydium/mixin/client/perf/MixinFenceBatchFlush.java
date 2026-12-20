package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.8 && < 26.2 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import org.polyfrost.polydium.client.perf.FenceBatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderSystem.class)
public abstract class MixinFenceBatchFlush {
    @Inject(method = "flipFrame", at = {
        @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwSwapBuffers(J)V", remap = false),
        @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/device/GpuDevice;presentFrame()V")
    })
    private static void polydium$fenceBeforeSwap(CallbackInfo ci) {
        FenceBatcher.flush();
    }

    @Inject(method = "flipFrame", at = {
        @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwSwapBuffers(J)V", shift = At.Shift.AFTER, remap = false),
        @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/device/GpuDevice;presentFrame()V", shift = At.Shift.AFTER)
    })
    private static void polydium$swapped(CallbackInfo ci) {
        FenceBatcher.swapped();
    }

    @Inject(method = "flipFrame", at = @At("RETURN"))
    private static void polydium$flushFences(CallbackInfo ci) {
        FenceBatcher.flush();
    }
}
*///?}
