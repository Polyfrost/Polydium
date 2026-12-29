package org.polyfrost.polydium.gl;

import com.mojang.blaze3d.opengl.GlTextureView;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import com.mojang.renderpearl.backend.opengl.GlConst;
import com.mojang.renderpearl.backend.opengl.GlDevice;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.KHRSynchronization2;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkDependencyInfo;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkMemoryBarrier2;
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures;
import org.polyfrost.polydium.client.perf.VulkanDynamicState;
import org.polyfrost.polydium.client.perf.VulkanSync;
import org.polyfrost.polydium.vulkan.RawGlTextures;
import org.polyfrost.polydium.vulkan.VulkanCommandEncoder;
import org.polyfrost.polydium.vulkan.VulkanDevice;
import org.polyfrost.polydium.vulkan.VulkanGpuBuffer;
import org.polyfrost.polydium.vulkan.VulkanGpuTexture;
import org.polyfrost.polydium.vulkan.VulkanUtils;

/**
 * The parts of the Vulkan backend that the translation layer records into.
 */
final class Host {
    private static final VulkanDevice DEVICE = VulkanDevice.current();
    private static final VulkanCommandEncoder ENCODER = DEVICE.createCommandEncoder();

    private Host() {
    }

    static VkDevice device() {
        return DEVICE.vkDevice();
    }

    static long vma() {
        return DEVICE.vma();
    }

    static boolean pushDescriptors() {
        return DEVICE.pushDescriptors();
    }

    static String vendor() {
        return DEVICE.getVendor();
    }

    /**
     * Features the device was created with.
     */
    static VkPhysicalDeviceFeatures features(MemoryStack stack) {
        // the backend turns on every feature the translation layer uses where the driver has it
        VkPhysicalDeviceFeatures features = VkPhysicalDeviceFeatures.calloc(stack);
        VK12.vkGetPhysicalDeviceFeatures(DEVICE.vkDevice().getPhysicalDevice(), features);
        return features;
    }

    static void fail(int result, String message) {
        VulkanUtils.crashIfFailure(DEVICE, result, message);
    }

    /**
     * Main command buffer, outside any render pass of the backend's own.
     */
    static VkCommandBuffer commandBuffer() {
        return ENCODER.commandBufferForGl();
    }

    /**
     * Runs before {@link #commandBuffer} in the same submission.
     */
    static VkCommandBuffer initCommandBuffer() {
        return ENCODER.objectInitCommandBuffer();
    }

    private static final long MEMORY = KHRSynchronization2.VK_ACCESS_2_MEMORY_READ_BIT_KHR | KHRSynchronization2.VK_ACCESS_2_MEMORY_WRITE_BIT_KHR;
    private static final VkDependencyInfo BARRIER = VkDependencyInfo.calloc().sType$Default().pMemoryBarriers(VkMemoryBarrier2.calloc(1).sType$Default()
            .srcStageMask(KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT_KHR).srcAccessMask(MEMORY)
            .dstStageMask(KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT_KHR | KHRSynchronization2.VK_PIPELINE_STAGE_2_HOST_BIT_KHR)
            .dstAccessMask(MEMORY | KHRSynchronization2.VK_ACCESS_2_HOST_READ_BIT_KHR));

    /**
     * Makes all earlier writes visible to later commands, and to the CPU once the submission has finished.
     */
    static void barrier(VkCommandBuffer cmd) {
        barrier(cmd, BARRIER);
    }

    /**
     * The backend skips binding what it thinks is still bound.
     */
    static void forgetBoundState() {
        VulkanDynamicState.reset();
    }

    /**
     * Has to come before every use of a texture that the backend uses as well.
     */
    static void use(int name) {
        GpuTexture texture = backendTexture(name);
        if (texture != null) ENCODER.useForGl(texture);
    }

    private static @Nullable GpuTexture backendTexture(int name) {
        return SharedNames.use(name) instanceof GpuTexture texture ? texture : null;
    }

    /**
     * Tells the backend that the image of a texture made with OpenGL goes away.
     */
    static void forget(int name) {
        RawGlTextures.forget(name);
    }

    /**
     * An image of the backend's. {@code glFormat} is the internal format that Minecraft's OpenGL backend would use.
     */
    record Image(long image, int vkFormat, int glFormat, int width, int height, int layers, int levels, boolean cube, boolean drawable) {
    }

    static @Nullable Image image(int name) {
        if (!(backendTexture(name) instanceof VulkanGpuTexture texture)) return null;
        int format = texture.vkFormat() == VK12.VK_FORMAT_D32_SFLOAT_S8_UINT ? GL30C.GL_DEPTH32F_STENCIL8 : GlConst.toGlInternalId(texture.getFormat());
        return new Image(texture.vkImage(), texture.vkFormat(), format, texture.getWidth(0), texture.getHeight(0), texture.getDepthOrLayers(), texture.getMipLevels(),
                (texture.usage() & GpuTexture.USAGE_CUBEMAP_COMPATIBLE) != 0, (texture.usage() & GpuTexture.USAGE_RENDER_ATTACHMENT) != 0);
    }

    /**
     * A buffer of the backend's. {@code mapped} is 0 when the CPU can't access it.
     */
    record Buffer(long buffer, long size, long mapped) {
    }

    static @Nullable Buffer buffer(int name) {
        return SharedNames.useBuffer(name) instanceof VulkanGpuBuffer.Direct buffer ? new Buffer(buffer.vkBuffer(), buffer.size(), buffer.glAddress()) : null;
    }

    static int name(GpuTexture texture) {
        // may also be a texture that a mod made with OpenGL and wrapped
        return ((com.mojang.blaze3d.opengl.GlTexture) texture).glId();
    }

    static int windowWidth() {
        Window window = Minecraft.getInstance().getWindow();
        // mods can use OpenGL before the game has stored its window
        return window == null ? 1 : Math.max(1, window.getWidth());
    }

    static int windowHeight() {
        Window window = Minecraft.getInstance().getWindow();
        return window == null ? 1 : Math.max(1, window.getHeight());
    }

    /**
     * What framebuffer 0 renders to.
     */
    static GpuTextureView createWindowTexture(int width, int height) {
        GpuTexture texture = DEVICE.createTexture("OpenGL window", GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_SRC | GpuTexture.USAGE_COPY_DST,
                TextureFormat.RGBA8, width, height, 1, 1);
        return DEVICE.createTextureView(texture);
    }

    static void barrier(VkCommandBuffer cmd, VkDependencyInfo info) {
        VulkanSync.pipelineBarrier(cmd, info);
    }

    static long submitIndex() {
        return ENCODER.currentSubmitIndex();
    }

    /**
     * Whether a submission has finished; submits it first when it's the current one and there is time to wait.
     */
    static boolean await(long submitIndex, long nanos) {
        // interrupts an open pass, within which nothing can be submitted
        if (nanos != 0 && submitIndex == submitIndex()) ENCODER.commandBufferForGl();
        return ENCODER.awaitSubmitCompletion(submitIndex, nanos);
    }

    static void submit() {
        ENCODER.commandBufferForGl();
        ENCODER.submit();
    }

    static void defer(Runnable action) {
        ENCODER.queueForDestroy(action::run);
    }

    /**
     * The texture that will be shown at the end of the frame, or null before the game has chosen one.
     */
    static @Nullable GpuTextureView presented() {
        return DEVICE.pendingPresent();
    }

    /**
     * Goes through GlStateManager so that its cache stays right.
     */
    static void unbindFramebuffer() {
        GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, 0);
    }

    /**
     * State that Minecraft's OpenGL backend changes so that clears reach every texel.
     */
    static void resetClearState() {
        GlStateManager._disableScissorTest();
        GlStateManager._depthMask(true);
        //? if >= 26.1 {
        GlStateManager._colorMask(15);
        //?} else
        /*GlStateManager._colorMask(true, true, true, true);*/
    }

    /**
     * Binds the framebuffer that Minecraft's OpenGL backend would use for a render pass.
     */
    static void bindFramebuffer(GpuTextureView color, @Nullable GpuTexture depth) {
        // the mixin plugin makes GlDevice the superclass of the Vulkan device
        DirectStateAccess access = ((GlDevice) (Object) DEVICE).directStateAccess();
        GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, ((GlTextureView) color).getFbo(access, depth));
    }

    static void present(GpuTextureView view) {
        DEVICE.presentTexture(view);
    }
}
