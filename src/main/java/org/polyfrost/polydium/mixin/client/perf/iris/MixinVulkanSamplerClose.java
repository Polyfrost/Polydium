package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.VulkanGpuSampler;
import org.polyfrost.polydium.client.perf.VulkanHeapHandles;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VulkanGpuSampler.class)
public class MixinVulkanSamplerClose {
    @Shadow
    @Final
    private long vkSampler;

    @Inject(method = "close", at = @At("HEAD"))
    private void polydium$closeSampler(CallbackInfo ci) {
        VulkanHeapHandles.closed(vkSampler);
    }
}
//?}
