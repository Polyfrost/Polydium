package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import net.minecraft.client.gui.screens.Screen;
import org.polyfrost.polydium.vulkan.IrisVulkan;
import org.polyfrost.polydium.vulkan.IrisVulkanGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.apiimpl.IrisApiV0Impl", remap = false)
public class MixinIrisVulkanApi {

    @Inject(method = "openMainIrisScreenObj", at = @At("HEAD"), cancellable = true)
    private void polydium$vulkan(Object parent, CallbackInfoReturnable<Object> cir) {
        if (IrisVulkanGate.applied)
            cir.setReturnValue(IrisVulkan.placeholder((Screen) parent));
    }
}
