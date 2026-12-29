package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.polyfrost.polydium.vulkan.VulkanActive;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "de.keksuccino.fancymenu.util.rendering.GuiBlurRenderer", remap = false)
public class MixinVulkanFancyMenu {
    @WrapOperation(method = {"executeQueuedBlurArea_FancyMenu", "_renderBlurArea"}, at = @At(value = "INVOKE", target = "Ljava/lang/ThreadLocal;set(Ljava/lang/Object;)V"), require = 0)
    private static void polydium$setScissor(ThreadLocal<Object> local, Object scissor, Operation<Void> original) {
        original.call(local, scissor);
        if (VulkanActive.active && scissor instanceof VulkanActive.Scissor s) VulkanActive.postPassScissor = s;
    }

    @WrapOperation(method = {"executeQueuedBlurArea_FancyMenu", "_renderBlurArea"}, at = @At(value = "INVOKE", target = "Ljava/lang/ThreadLocal;remove()V"), require = 0)
    private static void polydium$clearScissor(ThreadLocal<Object> local, Operation<Void> original) {
        original.call(local);
        VulkanActive.postPassScissor = null;
    }
}
