package org.polyfrost.polydium.mixin.client.perf.vulkan;

import org.polyfrost.lint.annotations.AllowInjector;

//? if >= 1.21.11 {
//? if >= 26.3 {
import com.mojang.renderpearl.backend.api.GpuSurfaceBackend;
import com.mojang.renderpearl.frontend.FrontendGpuSurface;
//?} else if >= 26.2 {
/*import com.mojang.renderpearl.api.device.GpuSurface;
import com.mojang.renderpearl.api.device.GpuSurfaceBackend;
*///?} else {
/*import org.polyfrost.polydium.vulkan.compat.GpuSurface;
import org.polyfrost.polydium.vulkan.compat.GpuSurfaceBackend;
*///?}
import org.polyfrost.polydium.client.perf.BackgroundDestroyer;
import org.polyfrost.polydium.client.perf.PresentThread;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@AllowInjector.DuckInterface(reason = "Mixin can stand down at runtime; callers check instanceof, which injection makes always true")
//? if >= 26.3 {
@Mixin(FrontendGpuSurface.class)
//?} else {
/*@Mixin(GpuSurface.class)
*///?}
//? if >= 26.2 {
public abstract class MixinGpuSurfaceDiscard implements PresentThread.Discard, PresentThread.SwapchainRelease {
//?} else
/*public abstract class MixinGpuSurfaceDiscard implements PresentThread.Discard {*/
    @Shadow
    @Final
    private GpuSurfaceBackend backend;

    @Shadow
    private boolean hasImageAcquired;

    @Shadow
    private boolean hasBlittedTexture;

    @Inject(method = "configure", at = @At("HEAD"))
    private void polydium$settleBeforeConfigure(CallbackInfo ci) {
        BackgroundDestroyer.windowChanging();
    }

    @Override
    public void polydium$discardAcquired() {
        if (!this.hasImageAcquired || this.hasBlittedTexture)
            throw new IllegalStateException("Only an acquired image that nothing was copied to can be discarded");

        ((PresentThread.Discard) this.backend).polydium$discardAcquired();
        this.hasImageAcquired = false;
    }
    //? if >= 26.2 {

    @Override
    public void polydium$releaseSwapchain() {
        if (this.hasImageAcquired)
            throw new IllegalStateException("Cannot release a surface while it is acquired");

        if (this.backend instanceof PresentThread.SwapchainRelease release)
            release.polydium$releaseSwapchain();
    }
    //?}
}
//?}
