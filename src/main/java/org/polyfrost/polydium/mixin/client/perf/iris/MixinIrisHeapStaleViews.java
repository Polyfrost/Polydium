package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 {
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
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

    @Inject(method = "begin", at = @At("HEAD"), require = 0)
    private void polydium$forgetWrittenHandles(long submission, CallbackInfo ci) {
        if (this.submission != submission) {
            this.written.clear();
        }
    }
}
//?}
