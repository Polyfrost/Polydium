package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import com.mojang.blaze3d.opengl.GlSampler;
import org.polyfrost.lint.annotations.AllowInjector;
import org.polyfrost.polydium.vulkan.VulkanGpuSampler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The mixin plugin makes the first class the superclass of the second, whose instances never ran its real constructor.
 */
@Mixin({GlSampler.class, VulkanGpuSampler.class})
public class MixinVulkanBackendListGlSampler {
    @AllowInjector.CancellableInject(reason = "The Vulkan sampler has none of the fields that the original reads")
    @Inject(method = "getId", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$translatedSampler(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this instanceof VulkanGpuSampler sampler) cir.setReturnValue(sampler.glId());
    }
}
