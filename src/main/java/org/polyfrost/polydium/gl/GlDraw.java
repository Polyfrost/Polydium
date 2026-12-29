package org.polyfrost.polydium.gl;

import static org.lwjgl.system.MemoryUtil.memCopy;
import static org.lwjgl.system.MemoryUtil.memGetAddress;
import static org.lwjgl.system.MemoryUtil.memGetByte;
import static org.lwjgl.system.MemoryUtil.memGetDouble;
import static org.lwjgl.system.MemoryUtil.memGetFloat;
import static org.lwjgl.system.MemoryUtil.memGetInt;
import static org.lwjgl.system.MemoryUtil.memGetLong;
import static org.lwjgl.system.MemoryUtil.memGetShort;
import static org.lwjgl.system.MemoryUtil.memPutFloat;
import static org.lwjgl.system.MemoryUtil.memPutInt;
import static org.lwjgl.system.MemoryUtil.memPutLong;
import static org.lwjgl.system.MemoryUtil.nmemCallocChecked;
import static org.lwjgl.system.MemoryUtil.nmemFree;

import java.util.Arrays;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL32C;
import org.lwjgl.vulkan.EXTIndexTypeUint8;
import org.lwjgl.vulkan.KHRPushDescriptor;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkRect2D;
import org.lwjgl.vulkan.VkViewport;
import org.polyfrost.polydium.gl.GlProgram.Resource;

/**
 * Draw and dispatch calls.
 */
public final class GlDraw {
    private static final int DESCRIPTOR = GlProgram.DESCRIPTOR;
    private static final long BIND_BUFFERS = nmemCallocChecked(GlVertexArray.ATTRIBUTES + 1, 8), BIND_OFFSETS = nmemCallocChecked(GlVertexArray.ATTRIBUTES + 1, 8);
    private static final VkViewport.Buffer VIEWPORT = VkViewport.calloc(1);
    private static final VkRect2D.Buffer SCISSOR = VkRect2D.calloc(1);
    /**
     * Every device with multi draw indirect takes this many draws in one call.
     */
    private static final int MAX_INDIRECT = 65535;

    /**
     * What the update template reads, and what is bound.
     */
    private static long descriptors = nmemCallocChecked(64, DESCRIPTOR), pushed = nmemCallocChecked(64, DESCRIPTOR);
    private static int descriptorCapacity = 64;

    // what the command buffer has bound
    private static long boundPipeline, boundIndexBuffer, boundIndexOffset;
    private static int boundIndexType;
    private static @Nullable GlProgram pushedProgram;
    private static int topology = -1;

    /**
     * Vertex layout of the last draw, see {@link Pipelines#get}.
     */
    static final int LAYOUT_SIZE = 1 + (GlVertexArray.ATTRIBUTES + 1) * 2 + GlVertexArray.ATTRIBUTES * 4;
    private static final int[] LAYOUT = new int[LAYOUT_SIZE];
    private static int layoutSize;
    /**
     * Whether the vertex data was converted for one draw only.
     */
    private static boolean converted;

    private static long dummyBuffer;

    private GlDraw() {
    }

    /**
     * Forgets what is bound, because something else recorded into the command buffer.
     */
    static void forget() {
        boundPipeline = boundIndexBuffer = 0;
        pushedProgram = null;
        GlState.invalidate();
    }

    /**
     * Sends all state that changed since the last draw. False when there is nothing to draw with.
     */
    private static boolean prepare(int mode) {
        GlProgram program = GlState.program;
        if (program == null || program.vertexModule == 0) return false;
        int wanted = topology(mode);
        if (wanted != topology) {
            topology = wanted;
            GlState.dirty |= Dirty.PIPELINE;
        }
        // reading a buffer back or binding a texture may end the pass or submit, so both come before anything is bound
        boolean vertices = converted || (GlState.dirty & (Dirty.VERTEX | Dirty.PROGRAM)) != 0;
        if (vertices) vertices(program);
        if ((GlState.dirty & (Dirty.DESCRIPTORS | Dirty.PROGRAM | Dirty.CONSTANTS | Dirty.FRAMEBUFFER)) != 0 || program.uploadedSerial != Frames.serial()) descriptors(program);
        Passes.ensure();

        VkCommandBuffer cmd = Frames.cmd();
        int dirty = GlState.dirty;
        if ((dirty & (Dirty.PIPELINE | Dirty.PROGRAM | Dirty.VERTEX | Dirty.FRAMEBUFFER)) != 0 || boundPipeline == 0) {
            long pipeline = Pipelines.get(program, topology, LAYOUT, layoutSize);
            if (pipeline != boundPipeline) VK12.vkCmdBindPipeline(cmd, VK12.VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline);
            boundPipeline = pipeline;
        }
        pushDescriptors(cmd, program, VK12.VK_PIPELINE_BIND_POINT_GRAPHICS);
        if ((vertices || (dirty & Dirty.VERTEX) != 0) && LAYOUT[0] > 0) VK12.nvkCmdBindVertexBuffers(cmd, 0, LAYOUT[0], BIND_BUFFERS, BIND_OFFSETS);
        if ((dirty & (Dirty.VIEWPORT | Dirty.FRAMEBUFFER)) != 0) viewport(cmd);
        if ((dirty & Dirty.DYNAMIC) != 0) dynamic(cmd);
        GlState.dirty = 0;
        return true;
    }

    private static int topology(int mode) {
        return switch (mode) {
            case GL11C.GL_POINTS -> VK12.VK_PRIMITIVE_TOPOLOGY_POINT_LIST;
            case GL11C.GL_LINES -> VK12.VK_PRIMITIVE_TOPOLOGY_LINE_LIST;
            case GL11C.GL_LINE_STRIP, GL11C.GL_LINE_LOOP -> VK12.VK_PRIMITIVE_TOPOLOGY_LINE_STRIP;
            case GL11C.GL_TRIANGLE_STRIP -> VK12.VK_PRIMITIVE_TOPOLOGY_TRIANGLE_STRIP;
            case GL11C.GL_TRIANGLE_FAN -> VK12.VK_PRIMITIVE_TOPOLOGY_TRIANGLE_FAN;
            case GL32C.GL_LINES_ADJACENCY -> VK12.VK_PRIMITIVE_TOPOLOGY_LINE_LIST_WITH_ADJACENCY;
            case GL32C.GL_LINE_STRIP_ADJACENCY -> VK12.VK_PRIMITIVE_TOPOLOGY_LINE_STRIP_WITH_ADJACENCY;
            case GL32C.GL_TRIANGLES_ADJACENCY -> VK12.VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST_WITH_ADJACENCY;
            case GL32C.GL_TRIANGLE_STRIP_ADJACENCY -> VK12.VK_PRIMITIVE_TOPOLOGY_TRIANGLE_STRIP_WITH_ADJACENCY;
            default -> VK12.VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST;
        };
    }

    /**
     * Quads and the like are not in the core profile.
     */
    private static boolean invalid(int mode) {
        if ((mode >= GL11C.GL_POINTS && mode <= GL11C.GL_TRIANGLE_FAN) || (mode >= GL32C.GL_LINES_ADJACENCY && mode <= GL32C.GL_TRIANGLE_STRIP_ADJACENCY)) return false;
        GlState.fail(GL11C.GL_INVALID_ENUM);
        return true;
    }

    /**
     * Fills {@link #LAYOUT} and the buffers to bind from the vertex array. Bindings keep their buffer and offset out of the
     * layout, so meshes in different buffers share pipelines.
     */
    private static void vertices(GlProgram program) {
        GlVertexArray array = GlState.vertexArray;
        converted = false;
        int bindings = 0, attributes = 0;
        int[] slots = SLOTS;
        Arrays.fill(slots, -1);
        for (int left = program.inputs; left != 0; left &= left - 1) {
            int location = Integer.numberOfTrailingZeros(left), kind = program.inputKinds[location];
            int binding = array.binding[location], stride = array.stride[binding], offset = array.relativeOffset[location];
            GlBuffer buffer = array.buffer[binding];
            int format = 0, slot;
            if ((array.enabled >> location & 1) == 0 || buffer == null || buffer.vkBuffer == 0) {
                long address = Ring.alloc(16, 16);
                for (int i = 0; i < 4; i++) memPutInt(address + i * 4L, GlState.constantAttributes[location * 4 + i]);
                slot = bindings++;
                bind(slot, Ring.buffer, Ring.offset, 0, 0);
                format = vec4(kind);
                offset = 0;
                // the ring is reused after this submission
                converted = true;
            } else {
                format = Pipelines.attributeFormat(array.size[location], array.type[location], array.normalized[location], kind);
                if (format == 0) {
                    slot = bindings++;
                    convert(slot, array, location, buffer, kind);
                    format = vec4(kind);
                    offset = 0;
                    converted = true;
                } else {
                    slot = slots[binding];
                    if (slot < 0) {
                        slot = slots[binding] = bindings++;
                        buffer.lastUsed = Frames.serial();
                        bind(slot, buffer.vkBuffer, buffer.offset + array.offset[binding], stride, array.divisor[binding]);
                    }
                }
            }
            int at = attributes++ * 4;
            ATTRIBUTES[at] = slot;
            ATTRIBUTES[at + 1] = offset;
            ATTRIBUTES[at + 2] = format;
            ATTRIBUTES[at + 3] = location;
        }
        LAYOUT[0] = bindings;
        System.arraycopy(BINDINGS, 0, LAYOUT, 1, bindings * 2);
        System.arraycopy(ATTRIBUTES, 0, LAYOUT, 1 + bindings * 2, attributes * 4);
        layoutSize = 1 + bindings * 2 + attributes * 4;
    }

    private static final int[] SLOTS = new int[GlVertexArray.ATTRIBUTES];
    private static final int[] BINDINGS = new int[(GlVertexArray.ATTRIBUTES + 1) * 2], ATTRIBUTES = new int[GlVertexArray.ATTRIBUTES * 4];

    private static void bind(int slot, long buffer, long offset, int stride, int divisor) {
        memPutLong(BIND_BUFFERS + slot * 8L, buffer);
        memPutLong(BIND_OFFSETS + slot * 8L, offset);
        BINDINGS[slot * 2] = stride;
        BINDINGS[slot * 2 + 1] = divisor;
    }

    private static int vec4(int kind) {
        return kind == Spirv.FLOAT ? VK12.VK_FORMAT_R32G32B32A32_SFLOAT : kind == Spirv.INT ? VK12.VK_FORMAT_R32G32B32A32_SINT : VK12.VK_FORMAT_R32G32B32A32_UINT;
    }

    /**
     * Rewrites an array the hardware can't fetch, such as doubles or plain integers read as floats, as four floats or integers.
     */
    // shortcut: converts the whole buffer for every draw, cache the result when a mod draws a lot this way
    private static void convert(int slot, GlVertexArray array, int location, GlBuffer buffer, int kind) {
        int binding = array.binding[location], stride = Math.max(1, array.stride[binding]), size = array.size[location], type = array.type[location];
        long start = array.offset[binding] + array.relativeOffset[location];
        long count = Math.floorDiv(buffer.size - start - GlArrays.elementSize(size, type), stride) + 1;
        long from = GlBuffers.readable(buffer) + start, target = Ring.alloc(Math.max(1, count) * 16, 16);
        for (long i = 0; i < count; i++) element(from + i * stride, target + i * 16, size, type, array.normalized[location], kind != Spirv.FLOAT);
        bind(slot, Ring.buffer, Ring.offset, 16, array.divisor[binding]);
    }

    private static void element(long from, long to, int size, int type, boolean normalized, boolean integer) {
        for (int c = 0; c < 4; c++) {
            double value = c == 3 ? 1 : 0, scale = 1;
            if (c < size) {
                switch (type) {
                    case GL11C.GL_DOUBLE -> value = memGetDouble(from + c * 8L);
                    case GL11C.GL_FLOAT -> value = memGetFloat(from + c * 4L);
                    case GL11C.GL_INT -> {
                        value = memGetInt(from + c * 4L);
                        scale = Integer.MAX_VALUE;
                    }
                    case GL11C.GL_UNSIGNED_INT -> {
                        value = memGetInt(from + c * 4L) & 0xFFFFFFFFL;
                        scale = 0xFFFFFFFFL;
                    }
                    case GL11C.GL_SHORT -> {
                        value = memGetShort(from + c * 2L);
                        scale = Short.MAX_VALUE;
                    }
                    case GL11C.GL_UNSIGNED_SHORT -> {
                        value = memGetShort(from + c * 2L) & 0xFFFF;
                        scale = 0xFFFF;
                    }
                    case GL11C.GL_BYTE -> {
                        value = memGetByte(from + c);
                        scale = Byte.MAX_VALUE;
                    }
                    default -> {
                        value = memGetByte(from + c) & 0xFF;
                        scale = 0xFF;
                    }
                }
                if (normalized) value = Math.max(value / scale, -1);
            }
            if (integer) memPutInt(to + c * 4L, (int) (long) value);
            else memPutFloat(to + c * 4L, (float) value);
        }
    }

    private static void viewport(VkCommandBuffer cmd) {
        VIEWPORT.x(GlState.viewportX).y(GlState.viewportY).width(Math.max(1, GlState.viewportWidth)).height(Math.max(1, GlState.viewportHeight))
                .minDepth(GlState.depthNear).maxDepth(GlState.depthFar);
        VK12.vkCmdSetViewport(cmd, 0, VIEWPORT);
        GlFramebuffer target = GlState.drawFramebuffer;
        int left = 0, bottom = 0, right = target.width, top = target.height;
        if (GlState.scissorTest) {
            left = Math.clamp(GlState.scissorX, 0, right);
            bottom = Math.clamp(GlState.scissorY, 0, top);
            right = Math.clamp((long) GlState.scissorX + GlState.scissorWidth, left, right);
            top = Math.clamp((long) GlState.scissorY + GlState.scissorHeight, bottom, top);
        }
        SCISSOR.offset().set(left, bottom);
        SCISSOR.extent().set(right - left, top - bottom);
        VK12.vkCmdSetScissor(cmd, 0, SCISSOR);
    }

    private static void dynamic(VkCommandBuffer cmd) {
        boolean offset = GlState.polygonMode == GL11C.GL_LINE ? GlState.polygonOffsetLine : GlState.polygonOffsetFill;
        VK12.vkCmdSetDepthBias(cmd, offset ? GlState.polygonOffsetUnits : 0f, 0f, offset ? GlState.polygonOffsetFactor : 0f);
        VK12.vkCmdSetLineWidth(cmd, Vk.wideLines ? Math.clamp(GlState.lineWidth, 1f, Vk.maxLineWidth) : 1f);
        VK12.vkCmdSetBlendConstants(cmd, GlState.blendColor);
        int front = VK12.VK_STENCIL_FACE_FRONT_BIT, back = VK12.VK_STENCIL_FACE_BACK_BIT;
        VK12.vkCmdSetStencilCompareMask(cmd, front, GlState.stencilMask);
        VK12.vkCmdSetStencilCompareMask(cmd, back, GlState.stencilBackMask);
        VK12.vkCmdSetStencilWriteMask(cmd, front, GlState.stencilWriteMask);
        VK12.vkCmdSetStencilWriteMask(cmd, back, GlState.stencilBackWriteMask);
        VK12.vkCmdSetStencilReference(cmd, front, GlState.stencilRef);
        VK12.vkCmdSetStencilReference(cmd, back, GlState.stencilBackRef);
    }

    /**
     * Collects every descriptor of the program into native memory, uploading its plain uniforms on the way.
     */
    private static void descriptors(GlProgram program) {
        if (program.slots > descriptorCapacity) {
            nmemFree(descriptors);
            nmemFree(pushed);
            descriptorCapacity = program.slots * 2;
            descriptors = nmemCallocChecked(descriptorCapacity, DESCRIPTOR);
            pushed = nmemCallocChecked(descriptorCapacity, DESCRIPTOR);
            pushedProgram = null;
        }
        long serial = Frames.serial();
        if (program.uniformSize > 0 && (program.uniformVersion != program.uploadedVersion || program.uploadedSerial != serial)) {
            memCopy(program.uniformData, Ring.alloc(program.uniformSize, Vk.minUniformAlignment), program.uniformSize);
            program.uploadedBuffer = Ring.buffer;
            program.uploadedOffset = Ring.offset;
            program.uploadedVersion = program.uniformVersion;
        }
        program.uploadedSerial = serial;
        for (int r = 0; r < program.resources.size(); r++) {
            Resource resource = program.resources.get(r);
            for (int i = 0; i < resource.points.length; i++) descriptor(program, resource, resource.points[i], descriptors + (long) (resource.slot + i) * DESCRIPTOR);
        }
    }

    private static void descriptor(GlProgram program, Resource resource, int point, long at) {
        switch (resource.type) {
            case VK12.VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER -> {
                GlTexture texture = GlTextures.resolve(point, resource.target);
                Passes.beforeSample(texture);
                texture.lastUsed = Frames.serial();
                memPutLong(at, GlTextures.resolvedSampler);
                memPutLong(at + 8, texture.sampleView);
                memPutLong(at + 16, VK12.VK_IMAGE_LAYOUT_GENERAL);
            }
            case VK12.VK_DESCRIPTOR_TYPE_STORAGE_IMAGE -> {
                memPutLong(at, 0);
                memPutLong(at + 8, GlTextures.imageView(Math.min(point, GlState.IMAGE_UNITS - 1), resource.target));
                memPutLong(at + 16, VK12.VK_IMAGE_LAYOUT_GENERAL);
            }
            case VK12.VK_DESCRIPTOR_TYPE_UNIFORM_TEXEL_BUFFER, VK12.VK_DESCRIPTOR_TYPE_STORAGE_TEXEL_BUFFER -> {
                memPutLong(at, GlTextures.texelView(point, resource.type == VK12.VK_DESCRIPTOR_TYPE_STORAGE_TEXEL_BUFFER));
                memPutLong(at + 8, 0);
                memPutLong(at + 16, 0);
            }
            case VK12.VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER -> {
                if (resource.uniforms >= 0) buffer(at, program.uploadedBuffer, program.uploadedOffset + resource.uniforms, resource.size);
                else if (point >= GlState.UNIFORM_BINDINGS) bound(at, null, 0, 0, Vk.maxUniformBlockSize);
                else bound(at, GlState.uniformBuffers[point], GlState.uniformOffsets[point], GlState.uniformSizes[point], Vk.maxUniformBlockSize);
            }
            default -> {
                if (point >= GlState.STORAGE_BINDINGS) {
                    bound(at, null, 0, 0, Vk.maxStorageBlockSize);
                    return;
                }
                GlBuffer buffer = GlState.storageBuffers[point];
                bound(at, buffer, GlState.storageOffsets[point], GlState.storageSizes[point], Vk.maxStorageBlockSize);
                // shaders may write to it
                if (buffer != null) buffer.gpuWritten = Frames.serial();
            }
        }
    }

    private static void buffer(long at, long buffer, long offset, long range) {
        memPutLong(at, buffer);
        memPutLong(at + 8, offset);
        memPutLong(at + 16, range);
    }

    private static void bound(long at, @Nullable GlBuffer buffer, long offset, long size, long limit) {
        if (buffer == null || buffer.vkBuffer == 0 || offset >= buffer.size) {
            if (dummyBuffer == 0) {
                Memory.createBuffer(65536, true, false);
                dummyBuffer = Memory.handle;
            }
            buffer(at, dummyBuffer, 0, 65536);
            return;
        }
        buffer.lastUsed = Frames.serial();
        long rest = buffer.size - offset;
        buffer(at, buffer.vkBuffer, buffer.offset + offset, Math.min(size == 0 ? rest : Math.min(size, rest), limit));
    }

    private static void pushDescriptors(VkCommandBuffer cmd, GlProgram program, int bindPoint) {
        if (program.updateTemplate == 0) return;
        long bytes = (long) program.slots * DESCRIPTOR;
        boolean same = pushedProgram == program;
        for (long i = 0; same && i < bytes; i += 8) same = memGetLong(descriptors + i) == memGetLong(pushed + i);
        if (same) return;
        memCopy(descriptors, pushed, bytes);
        pushedProgram = program;
        if (program.pushesDescriptors()) KHRPushDescriptor.vkCmdPushDescriptorSetWithTemplateKHR(cmd, program.updateTemplate, program.pipelineLayout, 0, descriptors);
        else DescriptorSets.bind(cmd, program, bindPoint, descriptors);
    }

    private static void bindIndices(long buffer, long offset, int type) {
        if (buffer == boundIndexBuffer && offset == boundIndexOffset && type == boundIndexType) return;
        boundIndexBuffer = buffer;
        boundIndexOffset = offset;
        boundIndexType = type;
        VK12.vkCmdBindIndexBuffer(Frames.cmd(), buffer, offset, type);
    }

    private static int indexSize(int type) {
        return type == GL11C.GL_UNSIGNED_BYTE ? 1 : type == GL11C.GL_UNSIGNED_SHORT ? 2 : 4;
    }

    private static int indexType(int type) {
        return type == GL11C.GL_UNSIGNED_BYTE ? EXTIndexTypeUint8.VK_INDEX_TYPE_UINT8_EXT : type == GL11C.GL_UNSIGNED_SHORT ? VK12.VK_INDEX_TYPE_UINT16 : VK12.VK_INDEX_TYPE_UINT32;
    }

    private static int index(long data, int size, int i) {
        return size == 1 ? memGetByte(data + i) & 0xFF : size == 2 ? memGetShort(data + i * 2L) & 0xFFFF : memGetInt(data + i * 4L);
    }

    private static void arrays(int mode, int first, int count, int instances, int baseInstance) {
        if (invalid(mode) || count <= 0 || instances <= 0) return;
        if (!prepare(mode)) return;
        if (mode != GL11C.GL_LINE_LOOP) {
            VK12.vkCmdDraw(Frames.cmd(), count, instances, first, baseInstance);
            return;
        }
        long indices = Ring.alloc((count + 1) * 4L, 4);
        for (int i = 0; i < count; i++) memPutInt(indices + i * 4L, i);
        memPutInt(indices + count * 4L, 0);
        bindIndices(Ring.buffer, Ring.offset, VK12.VK_INDEX_TYPE_UINT32);
        VK12.vkCmdDrawIndexed(Frames.cmd(), count + 1, instances, 0, first, baseInstance);
    }

    private static void elements(int mode, int count, int type, long offset, int instances, int baseVertex, int baseInstance) {
        if (invalid(mode) || count <= 0 || instances <= 0) return;
        GlBuffer buffer = GlState.vertexArray.elementBuffer;
        if (buffer == null || buffer.vkBuffer == 0) {
            // the core profile has no indices in client memory
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        int size = indexSize(type);
        // drivers don't read past the end of a buffer either
        count = (int) Math.min(count, (buffer.size - offset) / size);
        if (count <= 0) return;
        if (GlState.primitiveRestart || GlState.primitiveRestartFixedIndex) {
            restarting(buffer, mode, count, type, offset, instances, baseVertex, baseInstance);
            return;
        }
        if (mode == GL11C.GL_LINE_LOOP || (size == 1 && !Vk.indexTypeUint8) || (offset & size - 1) != 0) {
            // reading the buffer may wait and submit, so it comes before the state is bound
            long source = GlBuffers.readable(buffer) + offset;
            if (!prepare(mode)) return;
            boolean loop = mode == GL11C.GL_LINE_LOOP;
            long out = Ring.alloc((count + 1) * 4L, 4);
            for (int i = 0; i < count; i++) memPutInt(out + i * 4L, index(source, size, i));
            if (loop) memPutInt(out + count * 4L, index(source, size, 0));
            bindIndices(Ring.buffer, Ring.offset, VK12.VK_INDEX_TYPE_UINT32);
            VK12.vkCmdDrawIndexed(Frames.cmd(), loop ? count + 1 : count, instances, 0, baseVertex, baseInstance);
            return;
        }
        if (!prepare(mode)) return;
        buffer.lastUsed = Frames.serial();
        bindIndices(buffer.vkBuffer, buffer.offset, indexType(type));
        VK12.vkCmdDrawIndexed(Frames.cmd(), count, instances, (int) (offset / size), baseVertex, baseInstance);
    }

    /**
     * Draws the runs between restart indices one by one, because Vulkan can't choose the index and restarts only strips.
     */
    private static void restarting(GlBuffer buffer, int mode, int count, int type, long offset, int instances, int baseVertex, int baseInstance) {
        boolean custom = GlState.primitiveRestart, fixed = GlState.primitiveRestartFixedIndex;
        int size = indexSize(type), restart = fixed ? -1 >>> (32 - size * 8) : GlState.primitiveRestartIndex, runs = 0;
        int[] ends = new int[count + 1];
        long data = GlBuffers.readable(buffer) + offset;
        for (int i = 0; i < count; i++) if (index(data, size, i) == restart) ends[runs++] = i;
        ends[runs++] = count;
        GlState.primitiveRestart = GlState.primitiveRestartFixedIndex = false;
        try {
            for (int i = 0, start = 0; i < runs; i++) {
                elements(mode, ends[i] - start, type, offset + (long) start * size, instances, baseVertex, baseInstance);
                start = ends[i] + 1;
            }
        } finally {
            GlState.primitiveRestart = custom;
            GlState.primitiveRestartFixedIndex = fixed;
        }
    }

    /**
     * Draws from a buffer of commands, which have the same layout in both APIs. {@code type} is 0 without indices.
     */
    private static void indirect(int mode, int type, long offset, int drawCount, int stride) {
        indirect(mode, type, offset, null, 0, drawCount, stride);
    }

    private static void indirectCount(int mode, int type, long offset, long countOffset, int maxDrawCount, int stride) {
        GlBuffer counts = GlState.parameterBuffer;
        if (counts == null || counts.vkBuffer == 0 || countOffset < 0 || countOffset + 4 > counts.size) GlState.fail(GL11C.GL_INVALID_OPERATION);
        else if (Vk.drawIndirectCount && drawable(mode, type)) indirect(mode, type, offset, counts, countOffset, maxDrawCount, stride);
        else indirect(mode, type, offset, Math.min(memGetInt(GlBuffers.readable(counts) + countOffset), maxDrawCount), stride);
    }

    /**
     * Whether Vulkan can draw this from a buffer as it is.
     */
    private static boolean drawable(int mode, int type) {
        return mode != GL11C.GL_LINE_LOOP && (type != GL11C.GL_UNSIGNED_BYTE || Vk.indexTypeUint8) && !GlState.primitiveRestart && !GlState.primitiveRestartFixedIndex;
    }

    /**
     * {@code counts} holds the number of draws, up to {@code drawCount}, unless it's null.
     */
    private static void indirect(int mode, int type, long offset, @Nullable GlBuffer counts, long countOffset, int drawCount, int stride) {
        GlBuffer commands = GlState.drawIndirectBuffer, indices = GlState.vertexArray.elementBuffer;
        if (invalid(mode) || drawCount <= 0) return;
        boolean indexed = type != 0;
        if (commands == null || commands.vkBuffer == 0 || (indexed && (indices == null || indices.vkBuffer == 0))) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        int size = indexed ? 20 : 16, step = stride == 0 ? size : stride;
        if (offset < 0 || offset + size > commands.size) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        drawCount = (int) Math.min(drawCount, (commands.size - offset - size) / step + 1);
        if (!drawable(mode, type)) {
            long at = GlBuffers.readable(commands) + offset;
            for (int i = 0; i < drawCount; i++, at += step) {
                if (indexed) elements(mode, memGetInt(at), type, (memGetInt(at + 8) & 0xFFFFFFFFL) * indexSize(type), memGetInt(at + 4), memGetInt(at + 12), memGetInt(at + 16));
                else arrays(mode, memGetInt(at + 8), memGetInt(at), memGetInt(at + 4), memGetInt(at + 12));
            }
            return;
        }
        if (!prepare(mode)) return;
        VkCommandBuffer cmd = Frames.cmd();
        commands.lastUsed = Frames.serial();
        if (indexed) {
            indices.lastUsed = Frames.serial();
            bindIndices(indices.vkBuffer, indices.offset, indexType(type));
        }
        if (counts != null) {
            counts.lastUsed = Frames.serial();
            int most = Math.min(MAX_INDIRECT, drawCount);
            if (indexed) VK12.vkCmdDrawIndexedIndirectCount(cmd, commands.vkBuffer, commands.offset + offset, counts.vkBuffer, counts.offset + countOffset, most, step);
            else VK12.vkCmdDrawIndirectCount(cmd, commands.vkBuffer, commands.offset + offset, counts.vkBuffer, counts.offset + countOffset, most, step);
            return;
        }
        for (int done = 0; done < drawCount; done += MAX_INDIRECT) {
            int count = Math.min(MAX_INDIRECT, drawCount - done);
            long start = commands.offset + offset + (long) done * step;
            if (indexed) VK12.vkCmdDrawIndexedIndirect(cmd, commands.vkBuffer, start, count, step);
            else VK12.vkCmdDrawIndirect(cmd, commands.vkBuffer, start, count, step);
        }
    }

    public static void glDrawArrays(int mode, int first, int count) {
        arrays(mode, first, count, 1, 0);
    }

    public static void glDrawArraysInstanced(int mode, int first, int count, int instances) {
        arrays(mode, first, count, instances, 0);
    }

    public static void glDrawArraysInstancedBaseInstance(int mode, int first, int count, int instances, int baseInstance) {
        arrays(mode, first, count, instances, baseInstance);
    }

    public static void nglMultiDrawArrays(int mode, long firsts, long counts, int drawCount) {
        for (int i = 0; i < drawCount; i++) arrays(mode, memGetInt(firsts + i * 4L), memGetInt(counts + i * 4L), 1, 0);
    }

    public static void nglDrawElements(int mode, int count, int type, long indices) {
        elements(mode, count, type, indices, 1, 0, 0);
    }

    public static void nglDrawRangeElements(int mode, int start, int end, int count, int type, long indices) {
        elements(mode, count, type, indices, 1, 0, 0);
    }

    public static void nglDrawElementsBaseVertex(int mode, int count, int type, long indices, int baseVertex) {
        elements(mode, count, type, indices, 1, baseVertex, 0);
    }

    public static void nglDrawRangeElementsBaseVertex(int mode, int start, int end, int count, int type, long indices, int baseVertex) {
        elements(mode, count, type, indices, 1, baseVertex, 0);
    }

    public static void nglDrawElementsInstanced(int mode, int count, int type, long indices, int instances) {
        elements(mode, count, type, indices, instances, 0, 0);
    }

    public static void nglDrawElementsInstancedBaseVertex(int mode, int count, int type, long indices, int instances, int baseVertex) {
        elements(mode, count, type, indices, instances, baseVertex, 0);
    }

    public static void nglDrawElementsInstancedBaseInstance(int mode, int count, int type, long indices, int instances, int baseInstance) {
        elements(mode, count, type, indices, instances, 0, baseInstance);
    }

    public static void nglDrawElementsInstancedBaseVertexBaseInstance(int mode, int count, int type, long indices, int instances, int baseVertex, int baseInstance) {
        elements(mode, count, type, indices, instances, baseVertex, baseInstance);
    }

    public static void nglMultiDrawElements(int mode, long counts, int type, long indices, int drawCount) {
        nglMultiDrawElementsBaseVertex(mode, counts, type, indices, drawCount, 0);
    }

    public static void nglMultiDrawElementsBaseVertex(int mode, long counts, int type, long indices, int drawCount, long baseVertices) {
        for (int i = 0; i < drawCount; i++) {
            elements(mode, memGetInt(counts + i * 4L), type, memGetAddress(indices + i * 8L), 1, baseVertices == 0 ? 0 : memGetInt(baseVertices + i * 4L), 0);
        }
    }

    public static void nglDrawArraysIndirect(int mode, long indirect) {
        indirect(mode, 0, indirect, 1, 0);
    }

    public static void nglDrawElementsIndirect(int mode, int type, long indirect) {
        indirect(mode, type, indirect, 1, 0);
    }

    public static void nglMultiDrawArraysIndirect(int mode, long indirect, int drawCount, int stride) {
        indirect(mode, 0, indirect, drawCount, stride);
    }

    public static void nglMultiDrawElementsIndirect(int mode, int type, long indirect, int drawCount, int stride) {
        indirect(mode, type, indirect, drawCount, stride);
    }

    public static void nglMultiDrawArraysIndirectCount(int mode, long indirect, long drawCount, int maxDrawCount, int stride) {
        indirectCount(mode, 0, indirect, drawCount, maxDrawCount, stride);
    }

    public static void nglMultiDrawElementsIndirectCount(int mode, int type, long indirect, long drawCount, int maxDrawCount, int stride) {
        indirectCount(mode, type, indirect, drawCount, maxDrawCount, stride);
    }

    private static @Nullable VkCommandBuffer prepareCompute() {
        GlProgram program = GlState.program;
        if (program == null || program.computePipeline == 0) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return null;
        }
        descriptors(program);
        VkCommandBuffer cmd = Passes.transfer();
        VK12.vkCmdBindPipeline(cmd, VK12.VK_PIPELINE_BIND_POINT_COMPUTE, program.computePipeline);
        pushedProgram = null;
        pushDescriptors(cmd, program, VK12.VK_PIPELINE_BIND_POINT_COMPUTE);
        return cmd;
    }

    public static void glDispatchCompute(int x, int y, int z) {
        VkCommandBuffer cmd = prepareCompute();
        if (cmd != null) VK12.vkCmdDispatch(cmd, x, y, z);
    }

    public static void glDispatchComputeIndirect(long offset) {
        GlBuffer commands = GlState.dispatchIndirectBuffer;
        if (commands == null || commands.vkBuffer == 0 || offset < 0 || offset + 12 > commands.size) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        VkCommandBuffer cmd = prepareCompute();
        if (cmd == null) return;
        commands.lastUsed = Frames.serial();
        VK12.vkCmdDispatchIndirect(cmd, commands.vkBuffer, commands.offset + offset);
    }
}
