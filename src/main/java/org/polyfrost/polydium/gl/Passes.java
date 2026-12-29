package org.polyfrost.polydium.gl;

import static org.lwjgl.system.MemoryUtil.memPutFloat;
import static org.lwjgl.system.MemoryUtil.memPutInt;

import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL12C;
import org.lwjgl.vulkan.KHRDynamicRendering;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkClearAttachment;
import org.lwjgl.vulkan.VkClearRect;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkRenderingAttachmentInfo;
import org.lwjgl.vulkan.VkRenderingInfo;

/**
 * Rendering passes on the draw framebuffer. A pass stays open over draws until something else has to be recorded, by this
 * layer or by the backend.
 */
final class Passes {
    private static final int ALPHA_AND_COLOR = 15;

    static boolean active;
    /**
     * Number of the active or last pass, see {@link GlTexture#pass}.
     */
    private static int id;

    private static @Nullable GlFramebuffer target;
    private static int targetVersion, targetStorage;
    private static int targetFormats = -1, targetWidth, targetHeight;
    /**
     * Whether the main command buffer has a write of this layer that no barrier covers yet.
     */
    private static boolean written;
    /**
     * Attachment the current target samples from, whose passes no longer restart for that.
     */
    private static @Nullable GlTexture feedback;

    private static final VkRenderingAttachmentInfo.Buffer COLORS = VkRenderingAttachmentInfo.calloc(GlFramebuffer.MAX_COLOR);
    private static final VkRenderingAttachmentInfo DEPTH = VkRenderingAttachmentInfo.calloc(), STENCIL = VkRenderingAttachmentInfo.calloc();
    private static final VkRenderingInfo INFO = VkRenderingInfo.calloc().sType$Default().layerCount(1);
    private static final VkClearAttachment.Buffer CLEARS = VkClearAttachment.calloc(GlFramebuffer.MAX_COLOR + 1);
    private static final VkClearRect.Buffer RECT = VkClearRect.calloc(1).layerCount(1);

    static {
        for (VkRenderingAttachmentInfo color : COLORS) prepare(color);
        prepare(DEPTH);
        prepare(STENCIL);
    }

    private Passes() {
    }

    private static void prepare(VkRenderingAttachmentInfo info) {
        info.sType$Default().imageLayout(VK12.VK_IMAGE_LAYOUT_GENERAL).storeOp(VK12.VK_ATTACHMENT_STORE_OP_STORE);
    }

    private static boolean continues(GlFramebuffer framebuffer) {
        if (!active || framebuffer != target || framebuffer.version != targetVersion) return false;
        if (targetStorage == GlFramebuffers.storageVersion) return true;
        // an attached texture that lost its image has ended the pass, but one that had none may have got one
        GlFramebuffers.update(framebuffer);
        if (framebuffer.formatId != targetFormats || framebuffer.width != targetWidth || framebuffer.height != targetHeight) return false;
        targetStorage = GlFramebuffers.storageVersion;
        return true;
    }

    /**
     * Starts or restarts rendering so that the next draw lands in the draw framebuffer.
     */
    static void ensure() {
        GlFramebuffer framebuffer = GlState.drawFramebuffer;
        if (continues(framebuffer)) return;
        end();
        begin(framebuffer, 0, false, false);
    }

    /**
     * Ends rendering if active. Needed before any transfer or barrier on the main command buffer.
     */
    static void end() {
        if (!active) return;
        active = false;
        written = true;
        KHRDynamicRendering.vkCmdEndRenderingKHR(Frames.cmd());
    }

    /**
     * Hands the command buffer back to the backend, which expects every write to be visible.
     */
    static void flush() {
        end();
        GlQueries.pause();
        if (written) Frames.fullBarrier(Frames.cmd());
        written = false;
        feedback = null;
        // the backend binds its own pipelines in between
        GlDraw.forget();
        Host.forgetBoundState();
    }

    /**
     * Main command buffer outside a pass, with every earlier write visible. The caller records one transfer or dispatch.
     */
    static VkCommandBuffer transfer() {
        end();
        VkCommandBuffer cmd = Frames.cmd();
        if (written) Frames.fullBarrier(cmd);
        written = true;
        return cmd;
    }

    /**
     * As {@link #transfer()}, for a command that reads or writes {@code texture}.
     */
    static VkCommandBuffer transfer(GlTexture texture) {
        if (texture.shared) Host.use(texture.hostName);
        VkCommandBuffer cmd = transfer();
        texture.lastUsed = Frames.serial();
        return cmd;
    }

    /**
     * Whether the active pass renders to the texture.
     */
    static boolean renders(GlTexture texture) {
        return active && texture.pass == id;
    }

    /**
     * Must be called when a texture gets bound to descriptors, before {@link #ensure}.
     */
    static void beforeSample(GlTexture texture) {
        if (texture.shared) Host.use(texture.hostName);
        // Sampling an attachment is undefined in GL, but reading depth with depth writes off works everywhere. One restart
        // shows what was drawn before; repeating it for every draw would cost a pass break each.
        if (active && texture.pass == id && texture != feedback && target == GlState.drawFramebuffer) {
            end();
            feedback = texture;
        }
    }

    /**
     * Makes later draws see what shaders or the current pass wrote.
     */
    static void barrier() {
        end();
        feedback = null;
    }

    private static void begin(GlFramebuffer framebuffer, int clearColors, boolean clearDepth, boolean clearStencil) {
        if (framebuffer == GlState.defaultFramebuffer) GlFramebuffers.prepareWindow();
        GlFramebuffers.update(framebuffer);
        int count = GlFramebuffers.formats(framebuffer.formatId).color().length;
        GlTexture depth = GlFramebuffers.depthAttachment(framebuffer), stencil = GlFramebuffers.stencilAttachment(framebuffer);
        for (int i = 0; i < count; i++) {
            GlTexture texture = GlFramebuffers.colorAttachment(framebuffer, i);
            if (texture != null && texture.shared) Host.use(texture.hostName);
        }
        if (depth != null && depth.shared) Host.use(depth.hostName);

        VkCommandBuffer cmd = Frames.cmd();
        if (written) Frames.fullBarrier(cmd);
        written = false;
        GlQueries.unpause();
        id++;
        if (framebuffer != target) feedback = null;

        for (int i = 0; i < count; i++) {
            GlTexture texture = GlFramebuffers.colorAttachment(framebuffer, i);
            int at = framebuffer.drawBuffers[i];
            attach(COLORS.get(i), texture, texture == null ? 0 : framebuffer.colorLevel[at], texture == null ? 0 : framebuffer.colorLayer[at], (clearColors >> i & 1) != 0);
        }
        attach(DEPTH, depth, framebuffer.depthLevel, framebuffer.depthLayer, clearDepth);
        attach(STENCIL, stencil, framebuffer.depthLevel, framebuffer.depthLayer, clearStencil);
        INFO.renderArea().extent().set(framebuffer.width, framebuffer.height);
        VkRenderingInfo.npColorAttachments(INFO.address(), COLORS);
        VkRenderingInfo.ncolorAttachmentCount(INFO.address(), count);
        INFO.pDepthAttachment(depth == null ? null : DEPTH).pStencilAttachment(stencil == null ? null : STENCIL);
        KHRDynamicRendering.vkCmdBeginRenderingKHR(cmd, INFO);

        active = true;
        target = framebuffer;
        targetVersion = framebuffer.version;
        targetStorage = GlFramebuffers.storageVersion;
        if (framebuffer.formatId != targetFormats || framebuffer.width != targetWidth || framebuffer.height != targetHeight) {
            targetFormats = framebuffer.formatId;
            targetWidth = framebuffer.width;
            targetHeight = framebuffer.height;
            GlState.dirty |= Dirty.FRAMEBUFFER | Dirty.VIEWPORT;
        }
    }

    private static void attach(VkRenderingAttachmentInfo info, @Nullable GlTexture texture, int level, int layer, boolean clear) {
        if (texture == null) {
            info.imageView(0);
            return;
        }
        info.imageView(GlTextures.attachmentView(texture, level, layer)).loadOp(clear ? VK12.VK_ATTACHMENT_LOAD_OP_CLEAR : VK12.VK_ATTACHMENT_LOAD_OP_LOAD);
        texture.pass = id;
        texture.lastUsed = Frames.serial();
    }

    /**
     * Clears attachments of the draw framebuffer, honoring scissor and write masks.
     *
     * @param outputs bit per draw buffer
     * @param color   four raw 32-bit values
     */
    static void clear(int outputs, boolean depth, boolean stencil, int[] color, float depthValue, int stencilValue) {
        GlFramebuffer framebuffer = GlState.drawFramebuffer;
        if (framebuffer == GlState.defaultFramebuffer) GlFramebuffers.prepareWindow();
        GlFramebuffers.update(framebuffer);
        int left = 0, bottom = 0, right = framebuffer.width, top = framebuffer.height;
        if (GlState.scissorTest) {
            left = Math.clamp(GlState.scissorX, 0, right);
            bottom = Math.clamp(GlState.scissorY, 0, top);
            right = Math.clamp((long) GlState.scissorX + GlState.scissorWidth, left, right);
            top = Math.clamp((long) GlState.scissorY + GlState.scissorHeight, bottom, top);
        }
        if (left >= right || bottom >= top) return;
        int outputCount = GlFramebuffers.formats(framebuffer.formatId).color().length;
        outputs &= (1 << outputCount) - 1;
        boolean covered = true;
        for (int i = 0; i < outputCount; i++) {
            GlTexture texture = GlFramebuffers.colorAttachment(framebuffer, i);
            if (texture == null || GlState.colorMask[i] == 0) outputs &= ~(1 << i);
            else if ((outputs >> i & 1) != 0) covered &= covers(framebuffer, texture, framebuffer.colorLevel[framebuffer.drawBuffers[i]]);
            if ((outputs >> i & 1) == 0 || GlState.colorMask[i] == ALPHA_AND_COLOR) continue;
            ensure();
            PixelDraw.clear(framebuffer.formatId, 1 << i, GlState.colorMask[i], color, 0, 0, left, bottom, right - left, top - bottom);
            outputs &= ~(1 << i);
        }
        GlTexture depthTexture = depth && GlState.depthMask ? GlFramebuffers.depthAttachment(framebuffer) : null;
        int stencilMask = GlState.stencilWriteMask & 255;
        GlTexture stencilTexture = stencil && stencilMask != 0 ? GlFramebuffers.stencilAttachment(framebuffer) : null;
        if (stencilTexture != null && stencilMask != 255) {
            ensure();
            PixelDraw.clear(framebuffer.formatId, 0, 0, color, stencilMask, stencilValue, left, bottom, right - left, top - bottom);
            stencilTexture = null;
        }
        if (outputs == 0 && depthTexture == null && stencilTexture == null) return;
        if (depthTexture != null) covered &= covers(framebuffer, depthTexture, framebuffer.depthLevel);

        if (covered && !continues(framebuffer) && right - left == framebuffer.width && top - bottom == framebuffer.height) {
            // the usual bind, clear, draw sequence becomes the load operation of one pass
            for (int i = 0; i < outputCount; i++) for (int c = 0; c < 4; c++) memPutInt(COLORS.get(i).clearValue().address() + c * 4L, color[c]);
            memPutFloat(DEPTH.clearValue().address(), depthValue);
            memPutInt(STENCIL.clearValue().address() + 4, stencilValue & 255);
            end();
            begin(framebuffer, outputs, depthTexture != null, stencilTexture != null);
            return;
        }

        ensure();
        int count = 0;
        for (int i = 0; i < outputCount; i++) {
            if ((outputs >> i & 1) == 0) continue;
            VkClearAttachment clear = CLEARS.get(count++).aspectMask(PixelFormats.COLOR).colorAttachment(i);
            for (int c = 0; c < 4; c++) clear.clearValue().color().int32(c, color[c]);
        }
        int planes = (depthTexture != null ? PixelFormats.DEPTH : 0) | (stencilTexture != null ? PixelFormats.STENCIL : 0);
        if (planes != 0) CLEARS.get(count++).aspectMask(planes).clearValue().depthStencil().depth(depthValue).stencil(stencilValue & 255);
        RECT.rect().offset().set(left, bottom);
        RECT.rect().extent().set(right - left, top - bottom);
        VK12.nvkCmdClearAttachments(Frames.cmd(), count, CLEARS.address(), 1, RECT.address());
    }

    private static boolean covers(GlFramebuffer framebuffer, GlTexture texture, int level) {
        return texture.target != GL12C.GL_TEXTURE_3D && Math.max(1, texture.width >> level) == framebuffer.width && Math.max(1, texture.height >> level) == framebuffer.height;
    }
}
