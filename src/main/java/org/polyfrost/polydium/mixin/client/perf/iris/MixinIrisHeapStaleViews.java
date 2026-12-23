package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 {
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.irisshaders.iris.vulkan.VulkanSamplerHeap;
import org.polyfrost.polydium.client.perf.VulkanHeapHandles;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Iris skips writes that match the cached handles, but drivers reuse the handle values of destroyed views
@Pseudo
@Mixin(targets = "net.irisshaders.iris.vulkan.VulkanSamplerHeap$Frame", remap = false)
public class MixinIrisHeapStaleViews {
    @Shadow
    @Final
    private Long2ObjectMap<?> written;

    @Shadow
    private long submission;

    @Unique
    private int polydium$closes;

    @Inject(method = "begin", at = @At("HEAD"), require = 0)
    private void polydium$forgetWrittenHandles(long submission, CallbackInfo ci) {
        if (this.submission != submission && polydium$closes != VulkanHeapHandles.closes()) {
            polydium$closes = VulkanHeapHandles.closes();
            this.written.clear();
        }
    }

    @Inject(method = "write", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/longs/Long2ObjectMap;put(JLjava/lang/Object;)Ljava/lang/Object;"), require = 0)
    private void polydium$trackHandles(VulkanSamplerHeap.DescriptorWrite write, CallbackInfo ci) {
        VulkanHeapHandles.written(write.view(), write.sampler());
    }
}
//?}
