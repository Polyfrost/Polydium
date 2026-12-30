package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 {
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.logging.LogUtils;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
//? if >= 26.3 {
import com.mojang.renderpearl.backend.api.CommandEncoderBackend;
//?} else
/*import com.mojang.blaze3d.systems.CommandEncoderBackend;*/
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuSurface;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTextureView;
import com.mojang.renderpearl.backend.vulkan.VulkanUtils;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkImageViewCreateInfo;
import org.lwjgl.vulkan.VkSurfaceCapabilitiesKHR;
import org.polyfrost.lint.annotations.AllowInjector;
import org.polyfrost.polydium.client.perf.PresentDraw;
//? if < 26.4
/*import org.polyfrost.polydium.client.perf.VulkanLegacyDevice;*/
import org.polyfrost.polydium.client.perf.VulkanDeferral;
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfileFlag;
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfiler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.slf4j.Logger;

import java.nio.LongBuffer;

@Mixin(VulkanGpuSurface.class)
public abstract class MixinVulkanPresentDraw {
    @Unique
    private static final Logger polydium$LOGGER = LogUtils.getLogger();

    @Shadow
    @Final
    private VulkanDevice device;

    @Shadow
    @Final
    private int swapchainImageFormat;

    @Shadow
    private int swapchainWidth;

    @Shadow
    private int swapchainHeight;

    @Shadow
    @Final
    private LongList swapchainImages;

    @Shadow
    @Final
    private long[] acquireSemaphores;

    @Shadow
    private int currentAcquireSemaphore;

    @Shadow
    private long[] presentSemaphores;

    @Shadow
    private int currentImageIndex;

    @Shadow
    private boolean swapchainOutOfDate;

    @Unique
    private final LongList polydium$swapchainViews = new LongArrayList();

    @Unique
    private boolean polydium$attachmentUsage;

    @Unique
    private @Nullable PresentDraw polydium$presentDraw;

    @Unique
    private boolean polydium$presentDrawFailed;

    @ModifyArg(method = "configure", at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VkSwapchainCreateInfoKHR;imageUsage(I)Lorg/lwjgl/vulkan/VkSwapchainCreateInfoKHR;", remap = false))
    private int polydium$attachmentUsage(int usage, @Local VkSurfaceCapabilitiesKHR capabilities) {
        this.polydium$attachmentUsage = PresentDraw.beatsBlit(this.device.vkDevice().getPhysicalDevice())
                && (capabilities.supportedUsageFlags() & VK10.VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT) != 0;
        return this.polydium$attachmentUsage ? usage | VK10.VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT : usage;
    }

    @Inject(method = "configure", at = @At("RETURN"))
    private void polydium$createSwapchainViews(CallbackInfo ci) {
        if (!this.polydium$attachmentUsage || !this.polydium$swapchainViews.isEmpty())
            return;

        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkImageViewCreateInfo viewInfo = VkImageViewCreateInfo.calloc(stack)
                    .sType$Default()
                    .viewType(VK10.VK_IMAGE_VIEW_TYPE_2D)
                    .format(this.swapchainImageFormat);
            viewInfo.subresourceRange().aspectMask(VK10.VK_IMAGE_ASPECT_COLOR_BIT).baseMipLevel(0).levelCount(1).baseArrayLayer(0).layerCount(1);
            LongBuffer pointer = stack.mallocLong(1);

            for (int i = 0; i < this.swapchainImages.size(); i++) {
                viewInfo.image(this.swapchainImages.getLong(i));

                int result = VK10.vkCreateImageView(this.device.vkDevice(), viewInfo, null, pointer);

                if (result < 0) {
                    polydium$LOGGER.warn("Failed to create swapchain image view ({}), presenting with blit", VulkanUtils.resultToString(result));
                    this.polydium$destroySwapchainViews();
                    return;
                }

                this.polydium$swapchainViews.add(pointer.get(0));
            }
        }
    }

    @Inject(method = "destroySwapchain", at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/KHRSwapchain;vkDestroySwapchainKHR(Lorg/lwjgl/vulkan/VkDevice;JLorg/lwjgl/vulkan/VkAllocationCallbacks;)V", remap = false))
    private void polydium$destroySwapchainViewsBeforeSwapchain(CallbackInfo ci) {
        this.polydium$destroySwapchainViews();
    }

    @Inject(method = "close", at = @At("TAIL"))
    private void polydium$closePresentDraw(CallbackInfo ci) {
        this.polydium$destroySwapchainViews();

        if (this.polydium$presentDraw != null) {
            this.polydium$presentDraw.close();
            this.polydium$presentDraw = null;
        }
    }

    @Unique
    private void polydium$destroySwapchainViews() {
        if (this.polydium$presentDraw != null)
            this.polydium$presentDraw.releaseTargets();

        for (int i = 0; i < this.polydium$swapchainViews.size(); i++)
            VK10.vkDestroyImageView(this.device.vkDevice(), this.polydium$swapchainViews.getLong(i), null);

        this.polydium$swapchainViews.clear();
    }

    @Unique
    private boolean polydium$dynamicRendering() {
        //? if >= 26.4 {
        return false;
        //?} else
        /*return ((VulkanLegacyDevice) this.device).polydium$dynamicRendering();*/
    }

    @Unique
    private @Nullable PresentDraw polydium$usablePresentDraw(GpuTextureView textureView) {
        if (this.polydium$presentDrawFailed
                || this.swapchainOutOfDate
                || this.currentImageIndex < 0
                || this.polydium$swapchainViews.size() != this.swapchainImages.size()
                || !(textureView instanceof VulkanGpuTextureView)
                || (textureView.texture().usage() & GpuTexture.USAGE_TEXTURE_BINDING) == 0
                || textureView.getWidth(0) != this.swapchainWidth
                || textureView.getHeight(0) != this.swapchainHeight)
            return null;

        PresentDraw draw = this.polydium$presentDraw;

        if (draw == null) {
            try {
                VkDevice vkDevice = this.device.vkDevice();
                draw = new PresentDraw(
                        vkDevice, this.swapchainImageFormat, this.polydium$dynamicRendering(), VulkanCommandEncoder.MAX_SUBMITS_IN_FLIGHT,
                        (name, source, vertex) -> PresentDraw.shadercModule(vkDevice, name, source, vertex)
                );
            } catch (RuntimeException e) {
                polydium$LOGGER.warn("Falling back to blit for present", e);
                this.polydium$presentDrawFailed = true;

                return null;
            }

            this.polydium$presentDraw = draw;
        }

        return draw.prepare(this.polydium$swapchainViews.getLong(this.currentImageIndex), this.swapchainWidth, this.swapchainHeight) ? draw : null;
    }

    @AllowInjector.CancellableInject(reason = "The draw records and submits the whole present, so vanilla must not blit too")
    @Inject(method = "blitFromTexture", at = @At("HEAD"), cancellable = true)
    private void polydium$presentWithDraw(CommandEncoderBackend commandEncoder, GpuTextureView textureView, CallbackInfo ci) {
        if (!(commandEncoder instanceof VulkanCommandEncoder encoder))
            return;

        PresentDraw draw = this.polydium$usablePresentDraw(textureView);

        if (draw == null)
            return;

        if (commandEncoder instanceof VulkanDeferral.Host host)
            host.polydium$general(textureView.texture());

        boolean profiled = GpuProfileFlag.ENABLED && GpuProfiler.recording;

        if (profiled)
            encoder.endCommandBuffer();

        VkCommandBuffer commandBuffer = encoder.allocateAndBeginTransientCommandBuffer();

        if (profiled)
            GpuProfiler.beginOp(commandBuffer, GpuProfiler.OP_PRESENT);

        draw.record(
                commandBuffer,
                this.swapchainImages.getLong(this.currentImageIndex),
                ((VulkanGpuTextureView) textureView).vkImageView(),
                this.polydium$swapchainViews.getLong(this.currentImageIndex),
                this.swapchainWidth,
                this.swapchainHeight
        );

        if (profiled)
            GpuProfiler.end(commandBuffer);

        VulkanUtils.crashIfFailure(this.device, VK10.vkEndCommandBuffer(commandBuffer), "Failed to end VkCommandBuffer");
        encoder.waitSemaphore(this.acquireSemaphores[this.currentAcquireSemaphore], 0L, VK10.VK_PIPELINE_STAGE_ALL_COMMANDS_BIT);
        encoder.execute(commandBuffer);
        encoder.signalSemaphore(this.presentSemaphores[this.currentImageIndex], 0L, VK10.VK_PIPELINE_STAGE_ALL_COMMANDS_BIT);
        ci.cancel();
    }
}
//?}
