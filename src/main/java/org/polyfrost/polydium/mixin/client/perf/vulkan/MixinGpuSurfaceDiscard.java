package org.polyfrost.polydium.mixin.client.perf.vulkan;

import org.polyfrost.lint.annotations.AllowInjector;

//? if >= 1.21.11 {
//? if >= 26.3 {
import com.mojang.renderpearl.backend.api.GpuSurfaceBackend;
import com.mojang.renderpearl.frontend.FrontendGpuSurface;
import com.mojang.renderpearl.api.device.SurfaceException;
//?} else if >= 26.2 {
/*import com.mojang.renderpearl.api.device.GpuSurface;
import com.mojang.renderpearl.api.device.SurfaceException;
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
//? if >= 26.2 {
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?}

@AllowInjector.DuckInterface(reason = "Mixin can stand down at runtime; callers check instanceof, which injection makes always true")
//? if >= 26.3 {
@Mixin(FrontendGpuSurface.class)
//?} else {
/*@Mixin(GpuSurface.class)
*///?}
//? if >= 26.2 {
public abstract class MixinGpuSurfaceDiscard implements PresentThread.Discard, PresentThread.SwapchainRelease, PresentThread.EarlyAcquire {
//?} else
/*public abstract class MixinGpuSurfaceDiscard implements PresentThread.Discard {*/
    @Shadow
    @Final
    private GpuSurfaceBackend backend;

    @Shadow
    private boolean hasImageAcquired;

    @Shadow
    private boolean hasBlittedTexture;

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

    @Unique
    private boolean polydium$holdsEarlyImage;

    @Unique
    private @Nullable SurfaceException polydium$earlyFailure;

    @Shadow
    public abstract void acquireNextTexture() throws SurfaceException;

    @Override
    public void polydium$acquireEarly() {
        try {
            this.acquireNextTexture();
            this.polydium$holdsEarlyImage = true;
        } catch (SurfaceException exception) {
            this.polydium$earlyFailure = exception;
        }
    }

    @Override
    public boolean polydium$hasEarlyAcquire() {
        return this.polydium$holdsEarlyImage || this.polydium$earlyFailure != null;
    }

    @Inject(method = "acquireNextTexture", at = @At("HEAD"), cancellable = true)
    private void polydium$claimEarlyAcquire(CallbackInfo ci) throws SurfaceException {
        if (!this.polydium$hasEarlyAcquire())
            return;

        @Nullable
        SurfaceException failure = this.polydium$earlyFailure;

        this.polydium$holdsEarlyImage = false;
        this.polydium$earlyFailure = null;

        if (failure != null)
            throw failure;

        ci.cancel();
    }

    @Inject(method = "isAcquired", at = @At("HEAD"), cancellable = true)
    private void polydium$hideEarlyImage(CallbackInfoReturnable<Boolean> cir) {
        if (this.polydium$holdsEarlyImage)
            cir.setReturnValue(false);
    }

    @Inject(method = {"configure", "close"}, at = @At("HEAD"))
    private void polydium$dropEarlyAcquire(CallbackInfo ci) {
        if (this.polydium$holdsEarlyImage)
            this.polydium$discardAcquired();

        this.polydium$holdsEarlyImage = false;
        this.polydium$earlyFailure = null;
    }
    //?}

    @Inject(method = "configure", at = @At("HEAD"))
    private void polydium$settleBeforeConfigure(CallbackInfo ci) {
        BackgroundDestroyer.windowChanging();
    }
}
//?}
