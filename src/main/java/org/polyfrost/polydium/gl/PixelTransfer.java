package org.polyfrost.polydium.gl;

import static org.lwjgl.system.MemoryUtil.memCopy;
import static org.lwjgl.system.MemoryUtil.memGetByte;
import static org.lwjgl.system.MemoryUtil.memGetFloat;
import static org.lwjgl.system.MemoryUtil.memGetInt;
import static org.lwjgl.system.MemoryUtil.memPutByte;
import static org.lwjgl.system.MemoryUtil.memPutFloat;
import static org.lwjgl.system.MemoryUtil.memPutInt;
import static org.lwjgl.system.MemoryUtil.memPutLong;
import static org.lwjgl.system.MemoryUtil.nmemAlloc;
import static org.lwjgl.system.MemoryUtil.nmemAllocChecked;
import static org.lwjgl.system.MemoryUtil.nmemFree;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL12C;
import org.lwjgl.opengl.GL13C;
import org.lwjgl.opengl.GL21C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.KHRSynchronization2;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkBufferImageCopy;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkDependencyInfo;
import org.lwjgl.vulkan.VkImageBlit;
import org.lwjgl.vulkan.VkImageCopy;
import org.lwjgl.vulkan.VkMemoryBarrier2;

/**
 * Moves pixels between client memory, buffers and images.
 *
 * <p>Uploads to textures the current submission has not used yet go to the upload command buffer, so they never break a
 * render pass.
 */
public final class PixelTransfer {
    static final int SWAP_BYTES = 0, LSB_FIRST = 1, ROW_LENGTH = 2, SKIP_ROWS = 3, SKIP_PIXELS = 4, ALIGNMENT = 5, SKIP_IMAGES = 6, IMAGE_HEIGHT = 7;
    /**
     * Added to the indices above for the GL_PACK_* values.
     */
    static final int PACK = 8;
    /**
     * glPixelStore state: unpack values at 0..7, pack values at 8..15.
     */
    static final int[] STORE = {0, 0, 0, 0, 0, 4, 0, 0, 0, 0, 0, 0, 0, 4, 0, 0};

    private static long readBuffer, readAllocation, readAddress, readSize;

    private PixelTransfer() {
    }

    /**
     * Index into {@link #STORE} for a GL_UNPACK_* or GL_PACK_* name, -1 for other enums.
     */
    static int storeIndex(int name) {
        return switch (name) {
            case GL12C.GL_UNPACK_SKIP_IMAGES -> SKIP_IMAGES;
            case GL12C.GL_UNPACK_IMAGE_HEIGHT -> IMAGE_HEIGHT;
            case GL12C.GL_PACK_SKIP_IMAGES -> PACK + SKIP_IMAGES;
            case GL12C.GL_PACK_IMAGE_HEIGHT -> PACK + IMAGE_HEIGHT;
            default -> name >= GL11C.GL_UNPACK_SWAP_BYTES && name <= GL11C.GL_UNPACK_ALIGNMENT ? name - GL11C.GL_UNPACK_SWAP_BYTES
                    : name >= GL11C.GL_PACK_SWAP_BYTES && name <= GL11C.GL_PACK_ALIGNMENT ? PACK + name - GL11C.GL_PACK_SWAP_BYTES : -1;
        };
    }

    public static void glPixelStorei(int name, int value) {
        int index = storeIndex(name);
        // The compressed block parameters (GL 4.2) only matter together with a row length.
        if (index < 0 && (name < 0x9127 || name > 0x912E)) GlState.error = GL11C.GL_INVALID_ENUM;
        else if (value < 0 || ((index & 7) == ALIGNMENT && (value > 8 || Integer.bitCount(value) != 1))) GlState.error = GL11C.GL_INVALID_VALUE;
        else if (index >= 0) STORE[index] = (index & 7) <= LSB_FIRST && value != 0 ? 1 : value;
    }

    public static void glPixelStoref(int name, float value) {
        glPixelStorei(name, Math.round(value));
    }

    /**
     * Upload command buffer, ready for a command that reads or writes an image which {@link GlTexture#unused} is true for.
     */
    static VkCommandBuffer uploadCmd() {
        VkCommandBuffer cmd = Frames.uploadCmd();
        Frames.fullBarrier(cmd);
        return cmd;
    }

    private static void region(long at, long offset, int rowLength, int imageHeight, int plane, boolean volume, int level, int x, int y, int z, int width, int height, int depth) {
        memPutLong(at, offset);
        memPutInt(at + 8, rowLength);
        memPutInt(at + 12, imageHeight);
        memPutInt(at + 16, plane);
        memPutInt(at + 20, level);
        memPutInt(at + 24, volume ? 0 : z);
        memPutInt(at + 28, volume ? 1 : depth);
        memPutInt(at + 32, x);
        memPutInt(at + 36, y);
        memPutInt(at + 40, volume ? z : 0);
        memPutInt(at + 44, width);
        memPutInt(at + 48, height);
        memPutInt(at + 52, volume ? depth : 1);
    }

    /**
     * Buffer to image copy. {@code main} forces the main command buffer because the source was written there.
     */
    private static void copyIn(GlTexture texture, int plane, int level, int x, int y, int z, int width, int height, int depth,
            long buffer, long offset, int rowLength, int imageHeight, boolean main) {
        VkCommandBuffer cmd = main || !texture.unused() ? Passes.transfer(texture) : uploadCmd();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            long region = stack.nmalloc(8, VkBufferImageCopy.SIZEOF);
            region(region, offset, rowLength, imageHeight, plane, texture.target == GL12C.GL_TEXTURE_3D, level, x, y, z, width, height, depth);
            VK12.nvkCmdCopyBufferToImage(cmd, buffer, texture.image, VK12.VK_IMAGE_LAYOUT_GENERAL, 1, region);
        }
    }

    private static boolean covers(GlTexture texture, int level, int x, int y, int z, int width, int height, int depth) {
        return x == 0 && y == 0 && z == 0 && width == Math.max(1, texture.width >> level) && height == Math.max(1, texture.height >> level)
                && depth == slices(texture, level);
    }

    /**
     * Whether a complete overwrite should go to a new image, so that it needs no render pass break.
     */
    private static boolean replaceable(GlTexture texture) {
        return !texture.shared && !texture.viewed && texture.levels == 1 && texture.lastUsed >= Frames.serial();
    }

    /**
     * Array layers, or slices of a 3D level.
     */
    static int slices(GlTexture texture, int level) {
        return texture.target == GL12C.GL_TEXTURE_3D ? Math.max(1, texture.depth >> level) : texture.layers;
    }

    private static boolean outside(GlTexture texture, int level, int x, int y, int z, int width, int height, int depth) {
        return level < 0 || level >= texture.levels || x < 0 || y < 0 || z < 0 || width < 0 || height < 0 || depth < 0
                || x + width > Math.max(1, texture.width >> level) || y + height > Math.max(1, texture.height >> level) || z + depth > slices(texture, level);
    }

    private static long rowStride(int store, int width, int pixelSize) {
        int length = STORE[store + ROW_LENGTH] > 0 ? STORE[store + ROW_LENGTH] : width;
        int alignment = STORE[store + ALIGNMENT];
        return (long) length * pixelSize + alignment - 1 & -alignment;
    }

    private static long imageStride(int store, int height, long rowStride) {
        return rowStride * (STORE[store + IMAGE_HEIGHT] > 0 ? STORE[store + IMAGE_HEIGHT] : height);
    }

    private static long skipped(int store, int pixelSize, long rowStride, long imageStride, boolean volume) {
        return (long) STORE[store + SKIP_PIXELS] * pixelSize + STORE[store + SKIP_ROWS] * rowStride + (volume ? STORE[store + SKIP_IMAGES] * imageStride : 0);
    }

    /**
     * glTexSubImage. {@code z} is a layer, cube face or slice; {@code pixels} an offset when an unpack buffer is bound.
     */
    static void upload(GlTexture texture, int level, int x, int y, int z, int width, int height, int depth, int format, int type, long pixels) {
        PixelFormats.Format image = texture.format;
        int order = PixelFormats.clientOrder(format), typeSize = PixelFormats.typeSize(type);
        if (order == 0 || typeSize == 0) {
            GlState.fail(GL11C.GL_INVALID_ENUM);
            return;
        }
        if (texture.image == 0 || outside(texture, level, x, y, z, width, height, depth)) {
            GlState.fail(texture.image == 0 ? GL11C.GL_INVALID_OPERATION : GL11C.GL_INVALID_VALUE);
            return;
        }
        boolean depthFormat = format == GL11C.GL_DEPTH_COMPONENT || format == GL30C.GL_DEPTH_STENCIL || format == GL11C.GL_STENCIL_INDEX;
        if (image.block() != 0 || depthFormat == (image.planes() == PixelFormats.COLOR)) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        if (width == 0 || height == 0 || depth == 0) return;
        GlBuffer source = GlState.pixelUnpackBuffer;
        if (source == null && pixels == 0) return;
        int planes = !depthFormat ? PixelFormats.COLOR : format == GL11C.GL_STENCIL_INDEX ? PixelFormats.STENCIL
                : format == GL11C.GL_DEPTH_COMPONENT ? PixelFormats.DEPTH : image.planes();
        planes &= image.planes();
        if (planes == 0) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        if (planes == image.planes() && replaceable(texture) && covers(texture, level, x, y, z, width, height, depth)) GlTextures.orphan(texture);

        int pixelSize = PixelFormats.pixelSize(order, type);
        long row = rowStride(0, width, pixelSize), slice = imageStride(0, height, row);
        long start = skipped(0, pixelSize, row, slice, depth > 1 || texture.target == GL12C.GL_TEXTURE_3D);
        if (source != null && (pixels < 0 || pixels + start + slice * (depth - 1) + row * (height - 1) + (long) width * pixelSize > source.size)) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        boolean swap = STORE[SWAP_BYTES] != 0 && typeSize > 1;
        if (depthFormat) {
            uploadDepth(texture, planes, level, x, y, z, width, height, depth, format, type, swap, row, slice,
                    (source == null ? pixels : GlBuffers.readable(source) + pixels) + start);
            return;
        }
        int imageOrder = PixelFormats.storageOrder(texture), imageType = PixelFormats.storageType(texture.vkFormat);
        int texel = PixelFormats.pixelSize(imageOrder, imageType);
        if (source != null) {
            long offset = source.offset + pixels + start;
            boolean direct = sameLayout(order, type, swap, imageOrder, imageType) && row % texel == 0 && slice % row == 0
                    && offset % texel == 0 && (offset & 3) == 0;
            if (direct) {
                boolean main = source.shared || source.gpuWritten >= Frames.serial();
                // a barrier precedes every upload, so bytes that were copied into the buffer earlier are there
                if (!main && texture.unused()) source.uploadSerial = Frames.serial();
                else source.lastUsed = Frames.serial();
                copyIn(texture, PixelFormats.COLOR, level, x, y, z, width, height, depth, source.vkBuffer, offset, (int) (row / texel), (int) (slice / row), main);
                return;
            }
            pixels += GlBuffers.readable(source);
        }
        long tightRow = (long) width * texel;
        long staging = Ring.alloc(tightRow * height * depth, 16);
        long buffer = Ring.buffer, offset = Ring.offset;
        PixelConvert.convert(pixels + start, order, type, swap, row, slice, staging, imageOrder, imageType, false, tightRow, tightRow * height,
                width, height, depth, false, image.integer());
        copyIn(texture, PixelFormats.COLOR, level, x, y, z, width, height, depth, buffer, offset, 0, 0, false);
    }

    private static boolean sameLayout(int order, int type, boolean swap, int imageOrder, int imageType) {
        int bytes = PixelConvert.byteOrder(order, type, swap);
        return bytes != 0 ? bytes == PixelConvert.byteOrder(imageOrder, imageType, false) : order == imageOrder && type == imageType && !swap;
    }

    private static void uploadDepth(GlTexture texture, int planes, int level, int x, int y, int z, int width, int height, int depth,
            int format, int type, boolean swap, long row, long slice, long pixels) {
        long count = (long) width * height * depth;
        if (format != GL30C.GL_DEPTH_STENCIL) {
            boolean stencil = planes == PixelFormats.STENCIL;
            int texel = stencil ? 1 : 4;
            long staging = Ring.alloc(count * texel, 16);
            long buffer = Ring.buffer, offset = Ring.offset;
            PixelConvert.convert(pixels, PixelFormats.RED, type, swap, row, slice, staging, PixelFormats.RED, stencil ? GL11C.GL_UNSIGNED_BYTE : GL11C.GL_FLOAT, false,
                    (long) width * texel, (long) width * texel * height, width, height, depth, false, stencil);
            copyIn(texture, planes, level, x, y, z, width, height, depth, buffer, offset, 0, 0, false);
            return;
        }
        boolean wide = type == GL30C.GL_FLOAT_32_UNSIGNED_INT_24_8_REV;
        long depths = Ring.alloc(count * 5, 16);
        long stencils = depths + count * 4;
        long buffer = Ring.buffer, offset = Ring.offset;
        long at = 0;
        for (int k = 0; k < depth; k++) {
            for (int j = 0; j < height; j++) {
                long from = pixels + k * slice + j * row;
                for (int i = 0; i < width; i++, at++) {
                    int first = memGetInt(from + i * (wide ? 8L : 4L)), second = wide ? memGetInt(from + i * 8L + 4) : first;
                    if (swap) {
                        first = Integer.reverseBytes(first);
                        second = Integer.reverseBytes(second);
                    }
                    memPutFloat(depths + at * 4, wide ? Float.intBitsToFloat(first) : (first >>> 8) / 16777215f);
                    memPutByte(stencils + at, (byte) second);
                }
            }
        }
        if ((planes & PixelFormats.DEPTH) != 0) copyIn(texture, PixelFormats.DEPTH, level, x, y, z, width, height, depth, buffer, offset, 0, 0, false);
        if ((planes & PixelFormats.STENCIL) != 0) copyIn(texture, PixelFormats.STENCIL, level, x, y, z, width, height, depth, buffer, offset + count * 4, 0, 0, false);
    }

    /**
     * glCompressedTexSubImage for block formats.
     */
    static void uploadCompressed(GlTexture texture, int level, int x, int y, int z, int width, int height, int depth, int size, long pixels) {
        PixelFormats.Format format = texture.format;
        long expected = PixelFormats.compressedSize(format, width, height, depth);
        if (texture.image == 0 || format.block() == 0 || outside(texture, level, x, y, z, width, height, depth) || size < expected) {
            GlState.fail(GL11C.GL_INVALID_VALUE);
            return;
        }
        GlBuffer source = GlState.pixelUnpackBuffer;
        if (source != null && (pixels < 0 || pixels + expected > source.size)) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        if (expected == 0 || (source == null && pixels == 0)) return;
        if (source != null) pixels += GlBuffers.readable(source);
        if (replaceable(texture) && covers(texture, level, x, y, z, width, height, depth)) GlTextures.orphan(texture);
        long staging = Ring.alloc(expected, 16);
        long buffer = Ring.buffer, offset = Ring.offset;
        memCopy(pixels, staging, expected);
        copyIn(texture, PixelFormats.COLOR, level, x, y, z, width, height, depth, buffer, offset, 0, 0, false);
    }

    private static void copyOut(GlTexture texture, int plane, int level, int x, int y, int z, int width, int height, int depth,
            long buffer, long offset, int rowLength, int imageHeight) {
        VkCommandBuffer cmd = Passes.transfer(texture);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            long region = stack.nmalloc(8, VkBufferImageCopy.SIZEOF);
            region(region, offset, rowLength, imageHeight, plane, texture.target == GL12C.GL_TEXTURE_3D, level, x, y, z, width, height, depth);
            VK12.nvkCmdCopyImageToBuffer(cmd, texture.image, VK12.VK_IMAGE_LAYOUT_GENERAL, buffer, 1, region);
            VkMemoryBarrier2.Buffer barrier = VkMemoryBarrier2.calloc(1, stack).sType$Default()
                    .srcStageMask(KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_TRANSFER_BIT_KHR).srcAccessMask(KHRSynchronization2.VK_ACCESS_2_TRANSFER_WRITE_BIT_KHR)
                    .dstStageMask(KHRSynchronization2.VK_PIPELINE_STAGE_2_HOST_BIT_KHR).dstAccessMask(KHRSynchronization2.VK_ACCESS_2_HOST_READ_BIT_KHR);
            Host.barrier(cmd, VkDependencyInfo.calloc(stack).sType$Default().pMemoryBarriers(barrier));
        }
    }

    /**
     * Copies texels into the read-back buffer, tightly packed. The data is there after {@link #finishReads}.
     */
    private static void read(GlTexture texture, int plane, int level, int x, int y, int z, int width, int height, int depth, long offset) {
        copyOut(texture, plane, level, x, y, z, width, height, depth, readBuffer, offset, 0, 0);
    }

    private static void reserveReads(long size) {
        if (size <= readSize) return;
        if (readBuffer != 0) Memory.destroyBuffer(readBuffer, readAllocation);
        readSize = Math.max(1 << 16, Long.highestOneBit(size - 1) << 1);
        Memory.createBuffer(readSize, true, true);
        readBuffer = Memory.handle;
        readAllocation = Memory.allocation;
        readAddress = Memory.mapped;
    }

    private static void finishReads() {
        Frames.finish(Frames.serial());
    }

    /**
     * glReadPixels and glGetTexImage. Parts outside the image stay untouched. Never waits when a pack buffer takes the texels as they are.
     *
     * @param size bytes the caller has room for at {@code pixels}
     */
    static void download(GlTexture texture, int level, int x, int y, int z, int width, int height, int depth, int format, int type, long size, long pixels) {
        PixelFormats.Format image = texture.format;
        int order = PixelFormats.clientOrder(format), typeSize = PixelFormats.typeSize(type);
        if (order == 0 || typeSize == 0) {
            GlState.fail(GL11C.GL_INVALID_ENUM);
            return;
        }
        boolean depthFormat = format == GL11C.GL_DEPTH_COMPONENT || format == GL30C.GL_DEPTH_STENCIL || format == GL11C.GL_STENCIL_INDEX;
        if (depthFormat == (image.planes() == PixelFormats.COLOR) || (format == GL30C.GL_DEPTH_STENCIL && image.planes() != (PixelFormats.DEPTH | PixelFormats.STENCIL))) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        int pixelSize = PixelFormats.pixelSize(order, type);
        long row = rowStride(PACK, width, pixelSize), slice = imageStride(PACK, height, row);
        int left = Math.max(x, 0), bottom = Math.max(y, 0);
        long start = skipped(PACK, pixelSize, row, slice, texture.target == GL12C.GL_TEXTURE_3D) + (long) (left - x) * pixelSize + (bottom - y) * row;
        width = Math.min(x + width, Math.max(1, texture.width >> level)) - left;
        height = Math.min(y + height, Math.max(1, texture.height >> level)) - bottom;
        if (width <= 0 || height <= 0 || depth <= 0) return;
        boolean swap = STORE[PACK + SWAP_BYTES] != 0 && typeSize > 1;
        GlBuffer target = GlState.pixelPackBuffer;
        long used = (long) width * pixelSize, end = start + slice * (depth - 1) + row * (height - 1) + used;
        if (end > size || (target != null && (pixels < 0 || pixels + end > target.size))) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        if (target != null) {
            pixels += start;
            if (downloadDirect(texture, level, left, bottom, z, width, height, depth, format, order, type, swap, row, slice, target, pixels)) return;
            long temporary = nmemAlloc(used * height * depth);
            downloadTo(texture, level, left, bottom, z, width, height, depth, format, order, type, swap, temporary, used, used * height);
            for (int k = 0; k < depth; k++) {
                for (int j = 0; j < height; j++) {
                    GlBuffers.nglBufferSubData(GL21C.GL_PIXEL_PACK_BUFFER, pixels + k * slice + j * row, used, temporary + (k * (long) height + j) * used);
                }
            }
            nmemFree(temporary);
        } else if (pixels != 0) {
            downloadTo(texture, level, left, bottom, z, width, height, depth, format, order, type, swap, pixels + start, row, slice);
        }
    }

    private static boolean downloadDirect(GlTexture texture, int level, int x, int y, int z, int width, int height, int depth, int format, int order, int type, boolean swap,
            long row, long slice, GlBuffer target, long pixels) {
        boolean depthOnly = format == GL11C.GL_DEPTH_COMPONENT && type == GL11C.GL_FLOAT && !swap;
        if (!depthOnly && texture.format.planes() != PixelFormats.COLOR) return false;
        int texel = depthOnly ? 4 : PixelFormats.texelSize(texture);
        long offset = target.offset + pixels;
        if (row % texel != 0 || slice % row != 0 || offset % texel != 0 || (offset & 3) != 0) return false;
        GlTexture source = texture;
        if (!depthOnly) {
            if (texture.format.base() == GL11C.GL_RGB) return false;
            int storageType = PixelFormats.storageType(texture.vkFormat);
            if (!sameLayout(order, type, swap, PixelFormats.storageOrder(texture), storageType)) {
                int bytes = PixelConvert.byteOrder(order, type, swap);
                boolean swizzled = depth == 1 && ((texture.vkFormat == VK12.VK_FORMAT_R8G8B8A8_UNORM && bytes == PixelFormats.BGRA)
                        || (texture.vkFormat == VK12.VK_FORMAT_B8G8R8A8_UNORM && bytes == PixelFormats.RGBA));
                if (!swizzled) return false;
                source = new GlTexture(0);
                source.target = GL11C.GL_TEXTURE_2D;
                GlTextures.storage(source, GL11C.GL_RGBA8, bytes == PixelFormats.BGRA ? GL12C.GL_BGRA : GL11C.GL_RGBA, width, height, 1, 1);
                blit(texture, level, z, source, 0, 0, x, y, x + width, y + height, 0, 0, width, height, PixelFormats.COLOR, false, false);
                x = y = z = level = 0;
            }
        }
        copyOut(source, depthOnly ? PixelFormats.DEPTH : PixelFormats.COLOR, level, x, y, z, width, height, depth, target.vkBuffer, offset, (int) (row / texel), (int) (slice / row));
        target.gpuWritten = target.lastUsed = Frames.serial();
        if (source != texture) GlTextures.release(source);
        return true;
    }

    private static void downloadTo(GlTexture texture, int level, int x, int y, int z, int width, int height, int depth, int format, int order, int type, boolean swap,
            long pixels, long row, long slice) {
        long count = (long) width * height * depth;
        if (format == GL30C.GL_DEPTH_STENCIL) {
            reserveReads(count * 5);
            read(texture, PixelFormats.DEPTH, level, x, y, z, width, height, depth, 0);
            read(texture, PixelFormats.STENCIL, level, x, y, z, width, height, depth, count * 4);
            finishReads();
            boolean wide = type == GL30C.GL_FLOAT_32_UNSIGNED_INT_24_8_REV;
            long at = 0;
            for (int k = 0; k < depth; k++) {
                for (int j = 0; j < height; j++) {
                    long to = pixels + k * slice + j * row;
                    for (int i = 0; i < width; i++, at++) {
                        float value = memGetFloat(readAddress + at * 4);
                        int stencil = memGetByte(readAddress + count * 4 + at) & 255;
                        int first = wide ? Float.floatToRawIntBits(value) : (int) (Math.clamp(value, 0f, 1f) * 16777215.0 + 0.5) << 8 | stencil;
                        memPutInt(to + i * (wide ? 8L : 4L), swap ? Integer.reverseBytes(first) : first);
                        if (wide) memPutInt(to + i * 8L + 4, swap ? Integer.reverseBytes(stencil) : stencil);
                    }
                }
            }
            return;
        }
        boolean stencil = format == GL11C.GL_STENCIL_INDEX;
        int plane = stencil ? PixelFormats.STENCIL : format == GL11C.GL_DEPTH_COMPONENT ? PixelFormats.DEPTH : PixelFormats.COLOR;
        int sourceOrder = plane == PixelFormats.COLOR ? PixelFormats.storageOrder(texture) : PixelFormats.RED;
        int sourceType = plane == PixelFormats.COLOR ? PixelFormats.storageType(texture.vkFormat) : stencil ? GL11C.GL_UNSIGNED_BYTE : GL11C.GL_FLOAT;
        if (texture.format.block() != 0) {
            Vk.LOGGER.warn("Reading a compressed texture as pixels is not supported");
            return;
        }
        int texel = PixelFormats.pixelSize(sourceOrder, sourceType);
        reserveReads(count * texel);
        read(texture, plane, level, x, y, z, width, height, depth, 0);
        finishReads();
        boolean opaque = texture.format.base() == GL11C.GL_RGB && PixelFormats.count(sourceOrder) == 4;
        PixelConvert.convert(readAddress, sourceOrder, sourceType, false, (long) width * texel, (long) width * texel * height,
                pixels, order, type, swap, row, slice, width, height, depth, opaque, texture.format.integer() || stencil);
    }

    static void downloadCompressed(GlTexture texture, int level, long room, long pixels) {
        int width = Math.max(1, texture.width >> level), height = Math.max(1, texture.height >> level), slices = slices(texture, level);
        long size = PixelFormats.compressedSize(texture.format, width, height, slices);
        if (size > room) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        reserveReads(size);
        read(texture, PixelFormats.COLOR, level, 0, 0, 0, width, height, slices, 0);
        finishReads();
        if (GlState.pixelPackBuffer != null) GlBuffers.nglBufferSubData(GL21C.GL_PIXEL_PACK_BUFFER, pixels, size, readAddress);
        else memCopy(readAddress, pixels, size);
    }

    /**
     * Integer rounding that keeps a clipped 1:1 blit exact.
     */
    private static int map(int value, int from0, int from1, int to0, int to1) {
        return (int) Math.round(to0 + (value - from0) * (double) (to1 - to0) / (from1 - from0));
    }

    /**
     * Copies a rectangle with scaling, flipping and format conversion, clipped to both images. Corners as in glBlitFramebuffer.
     */
    static void blit(GlTexture source, int sourceLevel, int sourceLayer, GlTexture target, int targetLevel, int targetLayer,
            int sx0, int sy0, int sx1, int sy1, int dx0, int dy0, int dx1, int dy1, int planes, boolean linear, boolean scissor) {
        if (sx0 == sx1 || sy0 == sy1 || dx0 == dx1 || dy0 == dy1) return;
        if (planes == PixelFormats.COLOR && source.format.integer() != target.format.integer()) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        int sourceWidth = Math.max(1, source.width >> sourceLevel), sourceHeight = Math.max(1, source.height >> sourceLevel);
        int targetWidth = Math.max(1, target.width >> targetLevel), targetHeight = Math.max(1, target.height >> targetLevel);
        int left = 0, bottom = 0, right = targetWidth, top = targetHeight;
        if (scissor && GlState.scissorTest) {
            left = Math.max(0, GlState.scissorX);
            bottom = Math.max(0, GlState.scissorY);
            right = (int) Math.min(right, (long) GlState.scissorX + GlState.scissorWidth);
            top = (int) Math.min(top, (long) GlState.scissorY + GlState.scissorHeight);
        }
        // Clip the source first, then the target; every cut moves the matching edge on the other side.
        int cs0 = Math.clamp(sx0, 0, sourceWidth), cs1 = Math.clamp(sx1, 0, sourceWidth), ct0 = Math.clamp(sy0, 0, sourceHeight), ct1 = Math.clamp(sy1, 0, sourceHeight);
        int cx0 = map(cs0, sx0, sx1, dx0, dx1), cx1 = map(cs1, sx0, sx1, dx0, dx1), cy0 = map(ct0, sy0, sy1, dy0, dy1), cy1 = map(ct1, sy0, sy1, dy0, dy1);
        cx0 = clampTo(cx0, left, right);
        cx1 = clampTo(cx1, left, right);
        cy0 = clampTo(cy0, bottom, top);
        cy1 = clampTo(cy1, bottom, top);
        if (cx0 == cx1 || cy0 == cy1) return;
        cs0 = Math.clamp(map(cx0, dx0, dx1, sx0, sx1), 0, sourceWidth);
        cs1 = Math.clamp(map(cx1, dx0, dx1, sx0, sx1), 0, sourceWidth);
        ct0 = Math.clamp(map(cy0, dy0, dy1, sy0, sy1), 0, sourceHeight);
        ct1 = Math.clamp(map(cy1, dy0, dy1, sy0, sy1), 0, sourceHeight);
        if (cs0 == cs1 || ct0 == ct1) return;

        boolean plain = cs1 - cs0 == cx1 - cx0 && ct1 - ct0 == cy1 - cy0;
        if (source == target && sourceLevel == targetLevel && sourceLayer == targetLayer && Math.min(cs0, cs1) < Math.max(cx0, cx1) && Math.min(cx0, cx1) < Math.max(cs0, cs1)
                && Math.min(ct0, ct1) < Math.max(cy0, cy1) && Math.min(cy0, cy1) < Math.max(ct0, ct1)) {
            int width = Math.abs(cs1 - cs0), height = Math.abs(ct1 - ct0), x = Math.min(cs0, cs1), y = Math.min(ct0, ct1);
            GlTexture copy = new GlTexture(0);
            copy.target = GL11C.GL_TEXTURE_2D;
            GlTextures.storage(copy, source.internalFormat, source.vkFormat == VK12.VK_FORMAT_B8G8R8A8_UNORM ? GL12C.GL_BGRA : GL11C.GL_RGBA, width, height, 1, 1);
            blit(source, sourceLevel, sourceLayer, copy, 0, 0, x, y, x + width, y + height, 0, 0, width, height, planes, false, false);
            blit(copy, 0, 0, target, targetLevel, targetLayer, cs0 - x, ct0 - y, cs1 - x, ct1 - y, cx0, cy0, cx1, cy1, planes, linear, false);
            GlTextures.release(copy);
            return;
        }
        if (target.shared) Host.use(target.hostName);
        VkCommandBuffer cmd = Passes.transfer(source);
        target.lastUsed = Frames.serial();
        if (planes != PixelFormats.COLOR && source.vkFormat != target.vkFormat) {
            depthThroughBuffer(cmd, source, sourceLevel, sourceLayer, target, targetLevel, targetLayer, Math.min(cs0, cs1), Math.min(ct0, ct1), Math.min(cx0, cx1), Math.min(cy0, cy1),
                    Math.abs(cx1 - cx0), Math.abs(cy1 - cy0), plain, planes);
            return;
        }
        boolean sourceVolume = source.target == GL12C.GL_TEXTURE_3D, targetVolume = target.target == GL12C.GL_TEXTURE_3D;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            if (plain && source.vkFormat == target.vkFormat) {
                VkImageCopy.Buffer region = VkImageCopy.calloc(1, stack);
                region.srcSubresource().set(planes, sourceLevel, sourceVolume ? 0 : sourceLayer, 1);
                region.dstSubresource().set(planes, targetLevel, targetVolume ? 0 : targetLayer, 1);
                region.srcOffset().set(Math.min(cs0, cs1), Math.min(ct0, ct1), sourceVolume ? sourceLayer : 0);
                region.dstOffset().set(Math.min(cx0, cx1), Math.min(cy0, cy1), targetVolume ? targetLayer : 0);
                region.extent().set(Math.abs(cx1 - cx0), Math.abs(cy1 - cy0), 1);
                VK12.vkCmdCopyImage(cmd, source.image, VK12.VK_IMAGE_LAYOUT_GENERAL, target.image, VK12.VK_IMAGE_LAYOUT_GENERAL, region);
                return;
            }
            // shortcut: sRGB colors aren't converted, draw instead of copying when a mod blits between sRGB and linear textures
            VkImageBlit.Buffer region = VkImageBlit.calloc(1, stack);
            region.srcSubresource().set(planes, sourceLevel, sourceVolume ? 0 : sourceLayer, 1);
            region.dstSubresource().set(planes, targetLevel, targetVolume ? 0 : targetLayer, 1);
            region.srcOffsets(0).set(cs0, ct0, sourceVolume ? sourceLayer : 0);
            region.srcOffsets(1).set(cs1, ct1, sourceVolume ? sourceLayer + 1 : 1);
            region.dstOffsets(0).set(cx0, cy0, targetVolume ? targetLayer : 0);
            region.dstOffsets(1).set(cx1, cy1, targetVolume ? targetLayer + 1 : 1);
            boolean smooth = linear && !source.format.integer() && planes == PixelFormats.COLOR;
            VK12.vkCmdBlitImage(cmd, source.image, VK12.VK_IMAGE_LAYOUT_GENERAL, target.image, VK12.VK_IMAGE_LAYOUT_GENERAL, region,
                    smooth ? VK12.VK_FILTER_LINEAR : VK12.VK_FILTER_NEAREST);
        }
    }

    /**
     * Copies texels without conversion, as in glCopyImageSubData.
     */
    static void copy(GlTexture source, int sourceLevel, int sourceX, int sourceY, int sourceZ, GlTexture target, int targetLevel, int targetX, int targetY, int targetZ,
            int width, int height, int depth) {
        int planes = source.format.planes();
        if (planes != target.format.planes() || (source.format.block() == target.format.block() && source.format.texelBits() != target.format.texelBits())) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        if (planes != PixelFormats.COLOR || (source.vkFormat != target.vkFormat && source.format.vk() == target.format.vk())) {
            for (int z = 0; z < depth; z++) {
                blit(source, sourceLevel, sourceZ + z, target, targetLevel, targetZ + z, sourceX, sourceY, sourceX + width, sourceY + height,
                        targetX, targetY, targetX + width, targetY + height, planes, false, false);
            }
            return;
        }
        if (target.shared) Host.use(target.hostName);
        VkCommandBuffer cmd = Passes.transfer(source);
        target.lastUsed = Frames.serial();
        boolean sourceVolume = source.target == GL12C.GL_TEXTURE_3D, targetVolume = target.target == GL12C.GL_TEXTURE_3D;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkImageCopy.Buffer region = VkImageCopy.calloc(1, stack);
            region.srcSubresource().set(planes, sourceLevel, sourceVolume ? 0 : sourceZ, sourceVolume ? 1 : depth);
            region.dstSubresource().set(planes, targetLevel, targetVolume ? 0 : targetZ, targetVolume ? 1 : depth);
            region.srcOffset().set(sourceX, sourceY, sourceVolume ? sourceZ : 0);
            region.dstOffset().set(targetX, targetY, targetVolume ? targetZ : 0);
            region.extent().set(width, height, sourceVolume || targetVolume ? depth : 1);
            VK12.vkCmdCopyImage(cmd, source.image, VK12.VK_IMAGE_LAYOUT_GENERAL, target.image, VK12.VK_IMAGE_LAYOUT_GENERAL, region);
        }
    }

    private static int clampTo(int value, int low, int high) {
        return Math.max(low, Math.min(value, Math.max(low, high)));
    }

    /**
     * Vulkan does not copy between depth formats, but the depth plane of both is 32-bit float in a buffer.
     */
    private static void depthThroughBuffer(VkCommandBuffer cmd, GlTexture source, int sourceLevel, int sourceLayer, GlTexture target, int targetLevel, int targetLayer,
            int sx, int sy, int dx, int dy, int width, int height, boolean plain, int planes) {
        if (!plain || (planes & PixelFormats.DEPTH) == 0) {
            Vk.LOGGER.warn("Scaled depth blit between different depth formats is not supported");
            return;
        }
        Memory.createBuffer((long) width * height * 4, false, false);
        long buffer = Memory.handle;
        Memory.destroyBuffer(buffer, Memory.allocation);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            long region = stack.nmalloc(8, VkBufferImageCopy.SIZEOF);
            region(region, 0, 0, 0, PixelFormats.DEPTH, false, sourceLevel, sx, sy, sourceLayer, width, height, 1);
            VK12.nvkCmdCopyImageToBuffer(cmd, source.image, VK12.VK_IMAGE_LAYOUT_GENERAL, buffer, 1, region);
            Frames.fullBarrier(cmd);
            region(region, 0, 0, 0, PixelFormats.DEPTH, false, targetLevel, dx, dy, targetLayer, width, height, 1);
            VK12.nvkCmdCopyBufferToImage(cmd, buffer, target.image, VK12.VK_IMAGE_LAYOUT_GENERAL, 1, region);
        }
    }

    /**
     * Fills the levels above the base level by repeated halving.
     */
    static void generateMipmap(GlTexture texture) {
        if (texture.image == 0 || (texture.definedLevels >> texture.baseLevel & 1) == 0 || texture.format.block() != 0) return;
        int largest = Math.max(texture.width, Math.max(texture.height, texture.depth));
        int levels = Math.min(texture.maxLevel + 1, 32 - Integer.numberOfLeadingZeros(largest));
        if (levels <= texture.baseLevel + 1) return;
        if (levels > texture.levels) {
            if (texture.immutable) levels = texture.levels;
            else GlTextures.reallocate(texture, levels);
        }
        VkCommandBuffer cmd = texture.unused() ? uploadCmd() : Passes.transfer(texture);
        boolean linear = !texture.format.integer() && (PixelFormats.features(texture.vkFormat) & VK12.VK_FORMAT_FEATURE_SAMPLED_IMAGE_FILTER_LINEAR_BIT) != 0
                && texture.format.planes() == PixelFormats.COLOR;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkImageBlit.Buffer region = VkImageBlit.calloc(1, stack);
            // shortcut: averages sRGB colors as if they were linear, which makes smaller levels a bit dark; draw them when a mod needs that
            for (int level = texture.baseLevel + 1; level < levels; level++) {
                region.srcSubresource().set(texture.format.planes(), level - 1, 0, texture.layers);
                region.dstSubresource().set(texture.format.planes(), level, 0, texture.layers);
                region.srcOffsets(1).set(Math.max(1, texture.width >> (level - 1)), Math.max(1, texture.height >> (level - 1)), Math.max(1, texture.depth >> (level - 1)));
                region.dstOffsets(1).set(Math.max(1, texture.width >> level), Math.max(1, texture.height >> level), Math.max(1, texture.depth >> level));
                VK12.vkCmdBlitImage(cmd, texture.image, VK12.VK_IMAGE_LAYOUT_GENERAL, texture.image, VK12.VK_IMAGE_LAYOUT_GENERAL, region,
                        linear ? VK12.VK_FILTER_LINEAR : VK12.VK_FILTER_NEAREST);
                Frames.fullBarrier(cmd);
                texture.definedLevels |= 1 << level;
            }
        }
        GlTextures.levelsChanged(texture);
    }

    static int faceOf(int target) {
        return target >= GL13C.GL_TEXTURE_CUBE_MAP_POSITIVE_X && target <= GL13C.GL_TEXTURE_CUBE_MAP_NEGATIVE_Z ? target - GL13C.GL_TEXTURE_CUBE_MAP_POSITIVE_X : 0;
    }
}
