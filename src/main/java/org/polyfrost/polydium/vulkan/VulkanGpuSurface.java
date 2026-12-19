package org.polyfrost.polydium.vulkan;

import com.mojang.blaze3d.systems.CommandEncoderBackend;
import org.polyfrost.polydium.vulkan.compat.GpuSurface;
import org.polyfrost.polydium.vulkan.compat.GpuSurfaceBackend;
import org.polyfrost.polydium.vulkan.compat.SurfaceException;
import org.polyfrost.polydium.client.perf.VulkanDeferral;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.client.perf.VulkanHooks;
import org.polyfrost.polydium.client.perf.VulkanSync;
import org.polyfrost.polydium.compat.CwbBorderlessPresent;
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfileFlag;
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfiler;
import org.polyfrost.polydium.vulkan.checkpoints.CheckpointExtension;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongArrays;
import it.unimi.dsi.fastutil.longs.LongList;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFWVulkan;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.KHRSurface;
import org.lwjgl.vulkan.KHRSwapchain;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkDependencyInfo;
import org.lwjgl.vulkan.VkExtent2D;
import org.lwjgl.vulkan.VkImageBlit;
import org.lwjgl.vulkan.VkImageMemoryBarrier2;
import org.lwjgl.vulkan.VkImageSubresourceLayers;
import org.lwjgl.vulkan.VkImageSubresourceRange;
import org.lwjgl.vulkan.VkMemoryBarrier2;
import org.lwjgl.vulkan.VkOffset3D;
import org.lwjgl.vulkan.VkPresentInfoKHR;
import org.lwjgl.vulkan.VkQueue;
import org.lwjgl.vulkan.VkSemaphoreCreateInfo;
import org.lwjgl.vulkan.VkSurfaceCapabilitiesKHR;
import org.lwjgl.vulkan.VkSurfaceFormatKHR;
import org.lwjgl.vulkan.VkSwapchainCreateInfoKHR;
import org.lwjgl.vulkan.VkSurfaceFormatKHR.Buffer;

@SuppressWarnings({"StatementSwitchToExpressionSwitch", "this-escape"}) // backported from vanilla's decompiled Vulkan backend and kept close to it
public class VulkanGpuSurface implements GpuSurfaceBackend {
    private final VulkanDevice device;
    private final VkQueue presentQueue;
    private final long surface;
    private final int swapchainImageFormat;
    private long swapchain;
    private int swapchainWidth;
    private int swapchainHeight;
    private final LongList swapchainImages = new LongArrayList();
    private final long[] acquireSemaphores = new long[VulkanCommandEncoder.MAX_SUBMITS_IN_FLIGHT];
    private int currentAcquireSemaphore = 0;
    private long[] presentSemaphores = LongArrays.EMPTY_ARRAY;
    private int currentImageIndex = -1;
    private @Nullable SurfaceException eatenException = null;
    private boolean swapchainSuboptimal;
    private boolean swapchainOutOfDate;
    private final Set<GpuSurface.PresentMode> supportedPresentModes;
    private final long windowHandle;
    private final boolean primary;
    private SlipstreamMac.@Nullable Presenter directPresenter;
    private boolean directPresenterFailed;

    public VulkanGpuSurface(final VulkanDevice device, final long windowHandle) {
        this(device, windowHandle, false);
    }

    /** @param primary whether this is the game window's surface, the only one Slipstream may present for */
    public VulkanGpuSurface(final VulkanDevice device, final long windowHandle, final boolean primary) {
        this.device = device;
        this.windowHandle = windowHandle;
        this.primary = primary;
        this.presentQueue = device.graphicsQueue().vkQueue();
        MemoryStack stack = MemoryStack.stackPush();

        try {
            LongBuffer handlePtr = stack.longs(0L);
            VulkanUtils.crashIfFailure(
                    device,
                    GLFWVulkan.glfwCreateWindowSurface(device.vkDevice().getPhysicalDevice().getInstance(), windowHandle, null, handlePtr),
                    "Failed to create window surface"
            );
            this.surface = handlePtr.get(0);
            IntBuffer countPtr = stack.callocInt(1);
            VulkanUtils.crashIfFailure(
                    device,
                    KHRSurface.vkGetPhysicalDeviceSurfacePresentModesKHR(device.vkDevice().getPhysicalDevice(), this.surface, countPtr, null),
                    "Failed to enumerate surface present modes"
            );
            int presentModeCount = countPtr.get(0);
            IntBuffer presentModes = stack.callocInt(presentModeCount);
            VulkanUtils.crashIfFailure(
                    device,
                    KHRSurface.vkGetPhysicalDeviceSurfacePresentModesKHR(device.vkDevice().getPhysicalDevice(), this.surface, countPtr, presentModes),
                    "Failed to enumerate surface present modes"
            );
            this.supportedPresentModes = Collections.unmodifiableSet(this.convertPresentModes(presentModes));
            IntBuffer formatCount = stack.callocInt(1);
            KHRSurface.vkGetPhysicalDeviceSurfaceFormatsKHR(device.vkDevice().getPhysicalDevice(), this.surface, formatCount, null);
            Buffer formatsBuffer = VkSurfaceFormatKHR.calloc(formatCount.get(0));
            KHRSurface.vkGetPhysicalDeviceSurfaceFormatsKHR(device.vkDevice().getPhysicalDevice(), this.surface, formatCount, formatsBuffer);
            this.swapchainImageFormat = this.pickSwapchainSurfaceFormat(formatsBuffer).format();
            MemoryUtil.memFree(formatsBuffer);
            VkSemaphoreCreateInfo semaphoreCreateInfo = VkSemaphoreCreateInfo.calloc(stack).sType$Default();
            LongBuffer semaphoreHandlePtr = stack.callocLong(1);

            for (int i = 0; i < this.acquireSemaphores.length; i++) {
                VulkanUtils.crashIfFailure(
                        device, VK12.vkCreateSemaphore(device.vkDevice(), semaphoreCreateInfo, null, semaphoreHandlePtr), "Failed to create VkSemaphore(binary)"
                );
                this.acquireSemaphores[i] = semaphoreHandlePtr.get(0);
            }
        } catch (Throwable var15) {
            if (stack != null) {
                try {
                    stack.close();
                } catch (Throwable var14) {
                    var15.addSuppressed(var14);
                }
            }

            throw var15;
        }

        if (stack != null) {
            stack.close();
        }
    }

    private Set<GpuSurface.PresentMode> convertPresentModes(final IntBuffer presentModes) {
        Set<GpuSurface.PresentMode> result = EnumSet.noneOf(GpuSurface.PresentMode.class);

        for (int i = 0; i < presentModes.limit(); i++) {
            int mode = presentModes.get(i);
            switch (mode) {
                case 0 :
                    result.add(GpuSurface.PresentMode.IMMEDIATE);
                    break;
                case 1 :
                    result.add(GpuSurface.PresentMode.MAILBOX);
                    break;
                case 2 :
                    result.add(GpuSurface.PresentMode.FIFO);
                    break;
                case 3 :
                    result.add(GpuSurface.PresentMode.FIFO_RELAXED);
            }
        }

        return result;
    }

    @Override
    public Collection<GpuSurface.PresentMode> supportedPresentModes() {
        return this.supportedPresentModes;
    }

    public VkSurfaceFormatKHR pickSwapchainSurfaceFormat(final Buffer formats) {
        for (VkSurfaceFormatKHR format : formats) {
            if (format.colorSpace() == 0 && (format.format() == 37 || format.format() == 44)) {
                return format;
            }
        }

        throw new IllegalStateException("Could not find compatible swapchain format");
    }

    private void throwIfFailure(final int result, final String message) throws SurfaceException {
        if (result == VK12.VK_ERROR_DEVICE_LOST) {
            VulkanUtils.crashIfFailure(this.device, result, message);
        }
        if (result < 0) {
            throw new SurfaceException(VulkanUtils.resultToString(result) + ": " + message);
        }
    }

    @Override
    public void close() {
        this.destroySwapchain();

        for (int i = 0; i < this.acquireSemaphores.length; i++) {
            VK12.vkDestroySemaphore(this.device.vkDevice(), this.acquireSemaphores[i], null);
        }

        KHRSurface.vkDestroySurfaceKHR(this.device.instance().vkInstance(), this.surface, null);
    }

    private void destroySwapchain() {
        this.closeDirectPresenter();
        if (this.swapchain != 0L) {
            this.device.graphicsQueue().waitIdle();
            VulkanHooks.beforeDestroySwapchain(this.device.vkDevice(), this.swapchain);
            KHRSwapchain.vkDestroySwapchainKHR(this.device.vkDevice(), this.swapchain, null);

            for (int i = 0; i < this.presentSemaphores.length; i++) {
                VK12.vkDestroySemaphore(this.device.vkDevice(), this.presentSemaphores[i], null);
            }

            this.presentSemaphores = LongArrays.EMPTY_ARRAY;
            this.swapchain = 0L;
        }
    }

    @Override
    public void releaseSwapchain() {
        this.destroySwapchain();
        this.swapchainSuboptimal = true;
        this.swapchainOutOfDate = true;
    }

    @Override
    public void configure(final GpuSurface.Configuration config) throws SurfaceException {
        this.destroySwapchain();

        try {
            MemoryStack stack = MemoryStack.stackPush();

            try {
                VkSurfaceCapabilitiesKHR surfaceCapabilities = VkSurfaceCapabilitiesKHR.calloc(stack);
                throwIfFailure(
                        KHRSurface.vkGetPhysicalDeviceSurfaceCapabilitiesKHR(this.device.vkDevice().getPhysicalDevice(), this.surface, surfaceCapabilities),
                        "Failed to get surface capabilities"
                );
                VkExtent2D minExtent = surfaceCapabilities.minImageExtent();
                VkExtent2D maxExtent = surfaceCapabilities.maxImageExtent();
                if (config.width() < minExtent.width()
                        || maxExtent.width() < config.width()
                        || config.height() < minExtent.height()
                        || maxExtent.height() < config.height()) {
                    throw new SurfaceException(
                            String.format(
                                    Locale.ROOT,
                                    "Requested swapchain extent (%d x %d) not within allowed extent: min(%d x %d) max(%d x %d)",
                                    config.width(),
                                    config.height(),
                                    minExtent.width(),
                                    minExtent.height(),
                                    maxExtent.width(),
                                    maxExtent.height()
                            )
                    );
                }

                VkSwapchainCreateInfoKHR swapchainCreateInfo = VkSwapchainCreateInfoKHR.calloc(stack).sType$Default();
                swapchainCreateInfo.surface(this.surface);
                int currentPresentMode = VulkanConst.toVk(config.presentMode());
                swapchainCreateInfo.minImageCount(Math.max(3, surfaceCapabilities.minImageCount()));
                swapchainCreateInfo.imageFormat(this.swapchainImageFormat);
                swapchainCreateInfo.imageColorSpace(0);
                swapchainCreateInfo.imageExtent(VkExtent2D.calloc(stack).set(config.width(), config.height()));
                swapchainCreateInfo.imageArrayLayers(1);
                swapchainCreateInfo.imageUsage(2);
                swapchainCreateInfo.imageSharingMode(0);
                swapchainCreateInfo.preTransform(surfaceCapabilities.currentTransform());
                swapchainCreateInfo.compositeAlpha(1);
                swapchainCreateInfo.presentMode(currentPresentMode);
                swapchainCreateInfo.clipped(true);
                CwbBorderlessPresent.chainSwapchain(swapchainCreateInfo);
                LongBuffer swapchainPtr = stack.callocLong(1);
                VulkanHooks.beforeCreateSwapchain(this.device.vkDevice(), swapchainCreateInfo, stack);
                throwIfFailure(KHRSwapchain.vkCreateSwapchainKHR(this.device.vkDevice(), swapchainCreateInfo, null, swapchainPtr), "Failed to create Swapchain");
                this.swapchain = swapchainPtr.get(0);
                VulkanHooks.afterCreateSwapchain(this.device.vkDevice(), this.swapchain, stack);
                IntBuffer imageCountPtr = stack.callocInt(1);
                throwIfFailure(KHRSwapchain.vkGetSwapchainImagesKHR(this.device.vkDevice(), this.swapchain, imageCountPtr, null), "Failed to get swapchain image count");
                int swapchainImageCount = imageCountPtr.get(0);
                LongBuffer swapchainImagesPtr = stack.callocLong(swapchainImageCount);
                throwIfFailure(
                        KHRSwapchain.vkGetSwapchainImagesKHR(this.device.vkDevice(), this.swapchain, imageCountPtr, swapchainImagesPtr), "Failed to get swapchain images"
                );
                this.swapchainImages.clear();

                for (int i = 0; i < swapchainImageCount; i++) {
                    this.swapchainImages.add(swapchainImagesPtr.get(i));
                }

                this.presentSemaphores = new long[swapchainImageCount];
                VkSemaphoreCreateInfo semaphoreCreateInfo = VkSemaphoreCreateInfo.calloc(stack).sType$Default();
                LongBuffer semaphoreHandlePtr = stack.callocLong(1);

                for (int i = 0; i < this.presentSemaphores.length; i++) {
                    throwIfFailure(VK12.vkCreateSemaphore(this.device.vkDevice(), semaphoreCreateInfo, null, semaphoreHandlePtr), "Failed to create VkSemaphore(binary)");
                    this.presentSemaphores[i] = semaphoreHandlePtr.get(0);
                }

                this.swapchainSuboptimal = false;
                this.swapchainOutOfDate = false;
                this.swapchainWidth = config.width();
                this.swapchainHeight = config.height();
            } catch (Throwable var17) {
                if (stack != null) {
                    try {
                        stack.close();
                    } catch (Throwable var16) {
                        var17.addSuppressed(var16);
                    }
                }

                throw var17;
            }

            if (stack != null) {
                stack.close();
            }
        } catch (SurfaceException var18) {
            this.swapchainSuboptimal = true;
            this.swapchainOutOfDate = true;
            throw var18;
        }
    }

    @Override
    public boolean isSuboptimal() {
        return this.swapchainSuboptimal;
    }

    private void closeDirectPresenter() {
        if (this.directPresenter != null) {
            this.directPresenter.close();
            this.directPresenter = null;
            this.currentImageIndex = -1;
        }
    }

    /**
     * With vsync off on macOS, present through Slipstream's IOSurfaces instead of the MoltenVK swapchain, so
     * frame submissions stop waiting on CAMetalLayer drawables. Returns true if this frame uses the presenter.
     */
    private boolean acquireDirect() {
        if (!this.primary || this.directPresenterFailed || !SlipstreamMac.available()) {
            return false;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.enableVsync().get() || minecraft.getWindow().isIconified()) {
            this.closeDirectPresenter();
            return false;
        }

        if (this.directPresenter == null) {
            this.directPresenter = SlipstreamMac.create(this.device.vkDevice(), this.windowHandle, this.swapchainWidth, this.swapchainHeight, this.swapchainImageFormat);
            this.directPresenterFailed = this.directPresenter == null;
            if (this.directPresenter == null) {
                return false;
            }
        }

        this.currentImageIndex = 0;
        return true;
    }

    @Override
    public void acquireNextTexture() throws SurfaceException {
        if (this.acquireDirect()) {
            return;
        }

        if (this.eatenException != null) {
            SurfaceException toThrow = this.eatenException;
            this.eatenException = null;
            throw new SurfaceException(toThrow);
        } else if (this.swapchainOutOfDate) {
            throw new IllegalStateException("Attempt to use out of date swapchain");
        } else {
            MemoryStack stack = MemoryStack.stackPush();

            try {
                IntBuffer frameIndexPtr = stack.callocInt(1);
                frameIndexPtr.put(0, -1);
                this.currentAcquireSemaphore++;
                this.currentAcquireSemaphore = this.currentAcquireSemaphore % this.acquireSemaphores.length;
                long acquireSemaphore = this.acquireSemaphores[this.currentAcquireSemaphore];
                long acquireStart = GpuProfileFlag.ENABLED ? GpuProfiler.presentStart() : 0L;
                int result = KHRSwapchain.vkAcquireNextImageKHR(this.device.vkDevice(), this.swapchain, 5000000000L, acquireSemaphore, 0L, frameIndexPtr);
                if (GpuProfileFlag.ENABLED)
                    GpuProfiler.presentWait(acquireStart, false);
                if (result == 2) {
                    List<CheckpointExtension.QueueCheckpoints> checkpoints = this.device.checkpointExtension().retrieveCheckpoints(false);
                    throw new IllegalStateException("GPU timeout attempting to acquire next frame: " + VulkanUtils.formatCheckpoints(checkpoints));
                }

                this.currentImageIndex = frameIndexPtr.get(0);
                if (result == -1000001004) {
                    this.swapchainSuboptimal = true;
                    this.swapchainOutOfDate = true;
                    throw new SurfaceException("Failed to acquire image, swapchain out of date");
                }

                if (result == 1000001003) {
                    this.swapchainSuboptimal = true;
                } else {
                    VulkanUtils.crashIfFailure(this.device, result, "Failed to acquire image");
                }
            } catch (Throwable var8) {
                if (stack != null) {
                    try {
                        stack.close();
                    } catch (Throwable var7) {
                        var8.addSuppressed(var7);
                    }
                }

                throw var8;
            }

            if (stack != null) {
                stack.close();
            }
        }
    }

    @Override
    public void blitFromTexture(final CommandEncoderBackend commandEncoder, final GpuTextureView textureView) {
        if (commandEncoder instanceof VulkanDeferral.Host host) {
            host.polydium$general(textureView.texture());
        }
        if (this.swapchainOutOfDate) {
            throw new IllegalStateException("Attempt to use out of date swapchain");
        } else {
            assert this.currentImageIndex != -1;

            SlipstreamMac.Presenter direct = this.directPresenter;
            if (direct != null && !direct.acquire()) {
                // every IOSurface is still queued on the GPU; drop this frame's blit instead of stalling
                return;
            }

            VulkanCommandEncoder vulkanCommandEncoder = (VulkanCommandEncoder) commandEncoder;
            boolean profiled = GpuProfileFlag.ENABLED && GpuProfiler.recording;
            if (profiled) {
                vulkanCommandEncoder.endCommandBuffer();
            }
            VkCommandBuffer blitCommandBuffer = vulkanCommandEncoder.allocateAndBeginTransientCommandBuffer();
            if (profiled) {
                GpuProfiler.beginOp(blitCommandBuffer, GpuProfiler.OP_PRESENT);
            }
            long swapchainImage = direct != null ? direct.image() : this.swapchainImages.getLong(this.currentImageIndex);
            recordAcquireBarrier(blitCommandBuffer, swapchainImage);
            this.recordBlit(blitCommandBuffer, textureView, swapchainImage);
            recordPresentBarrier(blitCommandBuffer, swapchainImage, direct != null);

            if (profiled) {
                GpuProfiler.end(blitCommandBuffer);
            }

            VulkanUtils.crashIfFailure(this.device, VK12.vkEndCommandBuffer(blitCommandBuffer), "Failed to end VkCommandBuffer");
            if (direct != null) {
                vulkanCommandEncoder.execute(blitCommandBuffer);
                vulkanCommandEncoder.signalSemaphore(direct.semaphore(), direct.submitted(), 65536L);
                return;
            }

            vulkanCommandEncoder.waitSemaphore(this.acquireSemaphores[this.currentAcquireSemaphore], 0L, 65536L);
            vulkanCommandEncoder.execute(blitCommandBuffer);
            vulkanCommandEncoder.signalSemaphore(this.presentSemaphores[this.currentImageIndex], 0L, 4096L);
        }
    }

    private static void recordAcquireBarrier(VkCommandBuffer commandBuffer, long swapchainImage) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkImageMemoryBarrier2.Buffer imageBarrier = VkImageMemoryBarrier2.calloc(1, stack).sType$Default();
            imageBarrier.srcStageMask(0L);
            imageBarrier.srcAccessMask(0L);
            imageBarrier.dstStageMask(4096L);
            imageBarrier.dstAccessMask(4096L);
            imageBarrier.oldLayout(0);
            imageBarrier.newLayout(7);
            imageBarrier.srcQueueFamilyIndex(-1);
            imageBarrier.dstQueueFamilyIndex(-1);
            imageBarrier.image(swapchainImage);
            setColorRange(imageBarrier.subresourceRange());
            VkDependencyInfo depinfo = VkDependencyInfo.calloc(stack).sType$Default();
            depinfo.pImageMemoryBarriers(imageBarrier);
            VulkanSync.pipelineBarrier(commandBuffer, depinfo);
        }
    }

    private void recordBlit(VkCommandBuffer commandBuffer, GpuTextureView textureView, long swapchainImage) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            int copyWidth = Math.min(this.swapchainWidth, textureView.getWidth(0));
            int copyHeight = Math.min(this.swapchainHeight, textureView.getHeight(0));
            VkOffset3D.Buffer srcOffsets = VkOffset3D.calloc(2, stack);
            srcOffsets.x(0).y(0).z(0);
            srcOffsets.position(1);
            srcOffsets.x(copyWidth).y(copyHeight).z(1);
            srcOffsets.position(0);
            boolean stretch = (copyWidth < this.swapchainWidth || copyHeight < this.swapchainHeight) && SodiumExtraMac.enabled();
            int dstWidth = stretch ? this.swapchainWidth : copyWidth;
            int dstHeight = stretch ? this.swapchainHeight : copyHeight;
            VkOffset3D.Buffer dstOffsets = VkOffset3D.calloc(2, stack);
            dstOffsets.x(0).y(dstHeight).z(0);
            dstOffsets.position(1);
            dstOffsets.x(dstWidth).y(0).z(1);
            dstOffsets.position(0);
            VkImageBlit.Buffer blitRegion = VkImageBlit.calloc(1, stack);
            setColorLayers(blitRegion.srcSubresource(), textureView.baseMipLevel());
            blitRegion.srcOffsets(srcOffsets);
            setColorLayers(blitRegion.dstSubresource(), 0);
            blitRegion.dstOffsets(dstOffsets);
            VK12.vkCmdBlitImage(commandBuffer, ((VulkanGpuTexture) textureView.texture()).vkImage(), 1, swapchainImage, 7, blitRegion, 0);
        }
    }

    private static void recordPresentBarrier(VkCommandBuffer commandBuffer, long swapchainImage, boolean direct) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkImageMemoryBarrier2.Buffer imageBarrier = VkImageMemoryBarrier2.calloc(1, stack).sType$Default();
            imageBarrier.srcStageMask(4096L);
            imageBarrier.srcAccessMask(4096L);
            imageBarrier.dstStageMask(65536L);
            imageBarrier.dstAccessMask(0L);
            imageBarrier.oldLayout(7);
            // IOSurfaces are read by Core Animation, not vkQueuePresentKHR, so they stay in GENERAL
            imageBarrier.newLayout(direct ? 1 : 1000001002);
            imageBarrier.srcQueueFamilyIndex(-1);
            imageBarrier.dstQueueFamilyIndex(-1);
            imageBarrier.image(swapchainImage);
            setColorRange(imageBarrier.subresourceRange());
            VkMemoryBarrier2.Buffer memoryBarrier = VkMemoryBarrier2.calloc(1, stack).sType$Default();
            memoryBarrier.srcStageMask(4096L);
            memoryBarrier.srcAccessMask(2048L);
            memoryBarrier.dstStageMask(65536L);
            memoryBarrier.dstAccessMask(98304L);
            VkDependencyInfo depinfo = VkDependencyInfo.calloc(stack).sType$Default();
            depinfo.pMemoryBarriers(memoryBarrier);
            depinfo.pImageMemoryBarriers(imageBarrier);
            VulkanSync.pipelineBarrier(commandBuffer, depinfo);
        }
    }

    private static void setColorRange(VkImageSubresourceRange range) {
        range.aspectMask(1);
        range.baseMipLevel(0);
        range.levelCount(1);
        range.baseArrayLayer(0);
        range.layerCount(1);
    }

    private static void setColorLayers(VkImageSubresourceLayers layers, int mipLevel) {
        layers.aspectMask(1);
        layers.mipLevel(mipLevel);
        layers.baseArrayLayer(0);
        layers.layerCount(1);
    }

    @Override
    public void present() {
        if (this.directPresenter != null) {
            long presentStart = GpuProfileFlag.ENABLED ? GpuProfiler.presentStart() : 0L;
            this.directPresenter.present();
            if (GpuProfileFlag.ENABLED)
                GpuProfiler.presentWait(presentStart, true);
            this.currentImageIndex = -1;
            return;
        }

        if (this.swapchainOutOfDate) {
            throw new IllegalStateException("Attempt to use out of date swapchain");
        } else {
            MemoryStack stack = MemoryStack.stackPush();

            try {
                VkPresentInfoKHR presentInfo = VkPresentInfoKHR.calloc(stack).sType$Default();
                presentInfo.pWaitSemaphores(stack.longs(this.presentSemaphores[this.currentImageIndex]));
                presentInfo.swapchainCount(1);
                presentInfo.pSwapchains(stack.longs(this.swapchain));
                presentInfo.pImageIndices(stack.ints(this.currentImageIndex));
                this.currentImageIndex = -1;
                VulkanHooks.beforePresent(this.presentQueue, presentInfo, stack);
                long presentStart = GpuProfileFlag.ENABLED ? GpuProfiler.presentStart() : 0L;
                int result = KHRSwapchain.vkQueuePresentKHR(this.presentQueue, presentInfo);
                if (GpuProfileFlag.ENABLED)
                    GpuProfiler.presentWait(presentStart, true);
                VulkanHooks.afterPresent(this.presentQueue, presentInfo, result, stack);
                if (result == -1000001004) {
                    this.swapchainSuboptimal = true;
                    this.swapchainOutOfDate = true;
                    this.eatenException = new SurfaceException("Failed to present image, swapchain out of date");
                } else if (result == 1000001003) {
                    this.swapchainSuboptimal = true;
                } else {
                    VulkanUtils.crashIfFailure(this.device, result, "Failed to present image");
                }
            } catch (Throwable var5) {
                if (stack != null) {
                    try {
                        stack.close();
                    } catch (Throwable var4) {
                        var5.addSuppressed(var4);
                    }
                }

                throw var5;
            }

            if (stack != null) {
                stack.close();
            }
        }
    }
}
