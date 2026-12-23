package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 {
import org.polyfrost.polydium.client.perf.VulkanHeapHandles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.vulkan.VulkanImage", remap = false)
public class MixinIrisImageClose {
    @Shadow
    private long view;

    @Inject(method = "close", at = @At("HEAD"), require = 0)
    private void polydium$closeView(CallbackInfo ci) {
        VulkanHeapHandles.closed(view);
    }
}
//?}
