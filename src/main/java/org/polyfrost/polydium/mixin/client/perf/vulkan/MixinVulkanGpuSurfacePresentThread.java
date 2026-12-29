package org.polyfrost.polydium.mixin.client.perf.vulkan;

import org.polyfrost.lint.annotations.AllowInjector;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.device.GpuSurface;
import com.mojang.renderpearl.api.device.SurfaceException;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuSurface;
import com.mojang.renderpearl.backend.vulkan.VulkanUtils;
import java.nio.IntBuffer;
import org.lwjgl.vulkan.KHRSwapchain;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VK13;
import org.lwjgl.vulkan.VkDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanQueue;
import org.lwjgl.vulkan.VkQueue;
import org.lwjgl.vulkan.VkSurfaceCapabilitiesKHR;
import org.polyfrost.polydium.client.perf.PresentThread;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@AllowInjector.DuckInterface(reason = "Mixin can stand down at runtime; callers check instanceof, which injection makes always true")
@Mixin(VulkanGpuSurface.class)
public abstract class MixinVulkanGpuSurfacePresentThread implements PresentThread.Discard, PresentThread.SwapchainRelease, PresentThread.TryAcquire {

    @Shadow
    @Final
    private VulkanDevice device;

    @Shadow
    @Final
    private VkQueue presentQueue;

    @Shadow
    private long swapchain;

    @Shadow
    @Final
    private long[] acquireSemaphores;

    @Shadow
    private int currentAcquireSemaphore;

    @Shadow
    private long[] presentSemaphores;

    @Shadow
    private int currentImageIndex;

    @SuppressWarnings("UnusedVariable") // write-only shadow: setting it updates the target's own state
    @Shadow
    private SurfaceException eatenException;

    @SuppressWarnings("UnusedVariable") // write-only shadow: setting it updates the target's own state
    @Shadow
    private boolean swapchainSuboptimal;

    @Shadow
    private boolean swapchainOutOfDate;

    @Unique
    private boolean polydium$polling;

    @Shadow
    public abstract void acquireNextTexture() throws SurfaceException;

    @Shadow
    private void destroySwapchain() {
        throw new AssertionError();
    }

    @Override
    public boolean polydium$tryAcquire() throws SurfaceException {
        this.polydium$polling = true;

        try {
            this.acquireNextTexture();
        } finally {
            this.polydium$polling = false;
        }

        return this.currentImageIndex != -1;
    }

    @WrapOperation(method = "acquireNextTexture", at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/KHRSwapchain;vkAcquireNextImageKHR(Lorg/lwjgl/vulkan/VkDevice;JJJJLjava/nio/IntBuffer;)I", remap = false))
    private int polydium$pollForImage(VkDevice vkDevice, long chain, long timeout, long semaphore, long fence, IntBuffer imageIndex, Operation<Integer> original) {
        if (!this.polydium$polling)
            return original.call(vkDevice, chain, timeout, semaphore, fence, imageIndex);

        int result = original.call(vkDevice, chain, 0L, semaphore, fence, imageIndex);

        if (result != VK12.VK_NOT_READY && result != VK12.VK_TIMEOUT)
            return result;

        this.currentAcquireSemaphore = Math.floorMod(this.currentAcquireSemaphore - 1, this.acquireSemaphores.length);
        imageIndex.put(0, -1);

        return VK12.VK_SUCCESS;
    }

    @Override
    public void polydium$releaseSwapchain() {
        if (this.currentImageIndex != -1)
            throw new IllegalStateException("Cannot release a swapchain while an image is acquired");

        if (this.swapchain == 0L)
            return;

        PresentThread.drain();
        this.destroySwapchain();
        this.swapchainSuboptimal = true;
        this.swapchainOutOfDate = true;
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void polydium$stopPresentThread(CallbackInfo ci) {
        PresentThread.vulkanSurface = false;
        PresentThread.stop();
    }

    @Inject(method = "configure", at = @At("HEAD"))
    private void polydium$drainBeforeConfigure(CallbackInfo ci) {
        PresentThread.vulkanSurface = true;
        PresentThread.drain();
    }

    @Inject(method = "acquireNextTexture", at = @At("HEAD"))
    private void polydium$drainPresentThread(CallbackInfo ci) {
        PresentThread.drain();
    }

    @Inject(method = "isSuboptimal", at = @At("HEAD"))
    private void polydium$drainBeforeSuboptimal(CallbackInfoReturnable<Boolean> cir) {
        PresentThread.drain();
    }

    @ModifyArg(method = "configure", at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VkSwapchainCreateInfoKHR;minImageCount(I)Lorg/lwjgl/vulkan/VkSwapchainCreateInfoKHR;"))
    private int polydium$spareUncappedImage(int imageCount, @Local(argsOnly = true) GpuSurface.Configuration config, @Local VkSurfaceCapabilitiesKHR capabilities) {
        if (!PresentThread.isUncapped(config.presentMode()))
            return imageCount;

        int maxImageCount = capabilities.maxImageCount();

        if (maxImageCount != 0 && imageCount + 1 > maxImageCount)
            return imageCount;

        return imageCount + 1;
    }

    @Inject(method = "present", at = @At("HEAD"), cancellable = true)
    private void polydium$handOffPresent(CallbackInfo ci) {
        if (!PresentThread.isCapturing()) {
            PresentThread.drain();
            return;
        }
        ci.cancel();

        if (this.swapchainOutOfDate)
            throw new IllegalStateException("Attempt to use out of date swapchain");

        long semaphore = this.presentSemaphores[this.currentImageIndex];
        long frameChain = this.swapchain;
        int imageIndex = this.currentImageIndex;

        this.currentImageIndex = -1;
        PresentThread.capture(() -> this.polydium$queuePresent(semaphore, frameChain, imageIndex));
    }

    @Override
    public void polydium$discardAcquired() {
        if (this.currentImageIndex == -1)
            throw new IllegalStateException("No swapchain image is acquired");

        try (VulkanQueue.Submission submission = this.device.graphicsQueue().beginSubmit()) {
            submission.waitSemaphore(this.acquireSemaphores[this.currentAcquireSemaphore], 0L, VK13.VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT);
        }

        this.currentImageIndex = -1;
    }

    @Unique
    private void polydium$queuePresent(long semaphore, long frameChain, int imageIndex) {
        int result = PresentThread.queuePresent(this.presentQueue, semaphore, frameChain, imageIndex);
        if (result == KHRSwapchain.VK_ERROR_OUT_OF_DATE_KHR) {
            this.swapchainSuboptimal = true;
            this.swapchainOutOfDate = true;
            this.eatenException = new SurfaceException("Failed to present image, swapchain out of date");
        } else if (result == KHRSwapchain.VK_SUBOPTIMAL_KHR) {
            this.swapchainSuboptimal = true;
        } else {
            VulkanUtils.crashIfFailure(this.device, result, "Failed to present image");
        }
    }
}
//?}
