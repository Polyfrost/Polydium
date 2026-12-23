package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTextureView;
import org.polyfrost.polydium.client.perf.VulkanHeapHandles;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VulkanGpuTextureView.class)
public class MixinVulkanViewClose {
    @Shadow
    @Final
    private long vkImageView;

    @Inject(method = "close", at = @At("HEAD"))
    private void polydium$closeView(CallbackInfo ci) {
        VulkanHeapHandles.closed(vkImageView);
    }
}
//?}
