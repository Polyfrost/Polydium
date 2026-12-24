package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import org.polyfrost.polydium.client.perf.OcclusionDepth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VulkanDevice.class)
public abstract class MixinVulkanGatherSwizzle {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void polydium$detectGatherSwizzle(CallbackInfo ci) {
        OcclusionDepth.detectGatherSupport(((VulkanDevice) (Object) this).vkDevice().getPhysicalDevice());
    }
}
//?}
