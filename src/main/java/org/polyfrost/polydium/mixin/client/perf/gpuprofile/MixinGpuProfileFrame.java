package org.polyfrost.polydium.mixin.client.perf.gpuprofile;

import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfiler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MixinGpuProfileFrame {
    @Inject(method = /*? if >= 26.1 {*/"renderFrame"/*?} else {*//*"runTick"*//*?}*/, at = @At("RETURN"))
    private void polydium$advanceGpuFrame(CallbackInfo ci) {
        GpuProfiler.frame();
    }
}
