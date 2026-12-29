package org.polyfrost.polydium.gl;

import static org.lwjgl.system.MemoryUtil.memAddress;
import static org.lwjgl.system.MemoryUtil.memPutByte;
import static org.lwjgl.system.MemoryUtil.memPutDouble;
import static org.lwjgl.system.MemoryUtil.memPutFloat;
import static org.lwjgl.system.MemoryUtil.memPutInt;
import static org.lwjgl.system.MemoryUtil.memPutLong;
import static org.lwjgl.system.MemoryUtil.memUTF8;

import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL12C;
import org.lwjgl.opengl.GL13C;
import org.lwjgl.opengl.GL14C;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL21C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL31C;
import org.lwjgl.opengl.GL32C;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GL40C;
import org.lwjgl.opengl.GL42C;
import org.lwjgl.opengl.GL43C;
import org.lwjgl.opengl.GL46C;

/**
 * State queries.
 */
public final class GlGet {
    private static final double[] VALUES = new double[16];
    /**
     * The values are colors or depths, which become integers by stretching -1..1 over the int range.
     */
    private static boolean stretched;

    private static long vendor, renderer, version, shadingLanguage, extensions;
    private static final long[] EXTENSION_NAMES = new long[GlSupport.EXTENSIONS.length];

    private GlGet() {
    }

    private static long string(String text) {
        return memAddress(memUTF8(text));
    }

    public static long nglGetString(int name) {
        if (version == 0) {
            vendor = string(Vk.vendorName);
            renderer = string(Vk.deviceName);
            version = string("4.5.0 Core Profile Context Polydium " + Vk.driverInfo);
            shadingLanguage = string("4.50");
            extensions = string(String.join(" ", GlSupport.EXTENSIONS));
        }
        return switch (name) {
            case GL11C.GL_VENDOR -> vendor;
            case GL11C.GL_RENDERER -> renderer;
            case GL11C.GL_VERSION -> version;
            case GL20C.GL_SHADING_LANGUAGE_VERSION -> shadingLanguage;
            case GL11C.GL_EXTENSIONS -> extensions;
            default -> {
                GlState.fail(GL11C.GL_INVALID_ENUM);
                yield 0;
            }
        };
    }

    public static void nglGetInternalformativ(int target, int format, int parameter, int count, long out) {
        // one sample per texel, and formats that work as they are
        int value = parameter == GL43C.GL_INTERNALFORMAT_PREFERRED ? format : 1;
        for (int i = 0; i < count; i++) memPutInt(out + i * 4L, i == 0 ? value : 0);
    }

    public static long nglGetStringi(int name, int index) {
        if (name != GL11C.GL_EXTENSIONS) {
            GlState.fail(GL11C.GL_INVALID_ENUM);
            return 0;
        }
        if (index < 0 || index >= GlSupport.EXTENSIONS.length) {
            GlState.fail(GL11C.GL_INVALID_VALUE);
            return 0;
        }
        if (EXTENSION_NAMES[index] == 0) EXTENSION_NAMES[index] = string(GlSupport.EXTENSIONS[index]);
        return EXTENSION_NAMES[index];
    }

    public static void nglGetFloatv(int name, long out) {
        int count = fetch(name);
        for (int i = 0; i < count; i++) memPutFloat(out + i * 4L, (float) VALUES[i]);
    }

    public static void nglGetIntegerv(int name, long out) {
        putInts(fetch(name), out);
    }

    public static void nglGetDoublev(int name, long out) {
        putDoubles(fetch(name), out);
    }

    public static void nglGetBooleanv(int name, long out) {
        putBooleans(fetch(name), out);
    }

    public static void nglGetInteger64v(int name, long out) {
        if (name == GL33C.GL_TIMESTAMP) memPutLong(out, System.nanoTime());
        else putLongs(fetch(name), out);
    }

    public static void nglGetIntegeri_v(int name, int index, long out) {
        putInts(fetch(name, index), out);
    }

    public static void nglGetInteger64i_v(int name, int index, long out) {
        putLongs(fetch(name, index), out);
    }

    public static void nglGetBooleani_v(int name, int index, long out) {
        putBooleans(fetch(name, index), out);
    }

    public static void nglGetFloati_v(int name, int index, long out) {
        int count = fetch(name, index);
        for (int i = 0; i < count; i++) memPutFloat(out + i * 4L, (float) VALUES[i]);
    }

    public static void nglGetDoublei_v(int name, int index, long out) {
        putDoubles(fetch(name, index), out);
    }

    private static long integer(double value) {
        return stretched ? stretch(value) : Math.round(value);
    }

    private static int stretch(double value) {
        return (int) Math.floor((4294967295.0 * value - 1.0) / 2.0 + 0.5);
    }

    private static void putInts(int count, long out) {
        for (int i = 0; i < count; i++) memPutInt(out + i * 4L, (int) integer(VALUES[i]));
    }

    private static void putLongs(int count, long out) {
        for (int i = 0; i < count; i++) memPutLong(out + i * 8L, integer(VALUES[i]));
    }

    private static void putDoubles(int count, long out) {
        for (int i = 0; i < count; i++) memPutDouble(out + i * 8L, VALUES[i]);
    }

    private static void putBooleans(int count, long out) {
        for (int i = 0; i < count; i++) memPutByte(out + i, (byte) (VALUES[i] != 0 ? 1 : 0));
    }

    private static int one(double value) {
        VALUES[0] = value;
        return 1;
    }

    private static int one(boolean value) {
        VALUES[0] = value ? 1 : 0;
        return 1;
    }

    private static int two(double a, double b) {
        VALUES[0] = a;
        VALUES[1] = b;
        return 2;
    }

    private static int four(double a, double b, double c, double d) {
        VALUES[0] = a;
        VALUES[1] = b;
        VALUES[2] = c;
        VALUES[3] = d;
        return 4;
    }

    private static int color(double a, double b, double c, double d) {
        stretched = true;
        return four(a, b, c, d);
    }

    private static int color(float[] values) {
        return color(values[0], values[1], values[2], values[3]);
    }

    private static int unit(double value) {
        stretched = true;
        return one(value);
    }

    private static int name(@Nullable GlBuffer buffer) {
        return one(buffer == null ? 0 : buffer.name);
    }

    private static int texture(int slot) {
        GlTexture texture = GlState.textures[GlState.activeTexture * GlState.TARGETS + slot];
        return one(texture == null ? 0 : texture.name);
    }

    /**
     * glDrawBuffer value of a fragment output.
     */
    static int drawBuffer(GlFramebuffer framebuffer, int output) {
        return buffer(framebuffer, output < framebuffer.drawBufferCount ? framebuffer.drawBuffers[output] : -1);
    }

    static int readBuffer() {
        return buffer(GlState.readFramebuffer, GlState.readFramebuffer.readBuffer);
    }

    private static int buffer(GlFramebuffer framebuffer, int attachment) {
        return attachment < 0 ? GL11C.GL_NONE : framebuffer.name == 0 ? GL11C.GL_BACK : GL30C.GL_COLOR_ATTACHMENT0 + attachment;
    }

    /**
     * Puts the value of a state variable into VALUES and returns how many there are, 0 after an error.
     */
    private static int fetch(int name) {
        stretched = false;
        return switch (name) {
            case GL11C.GL_VIEWPORT -> four(GlState.viewportX, GlState.viewportY, GlState.viewportWidth, GlState.viewportHeight);
            case GL11C.GL_SCISSOR_BOX -> four(GlState.scissorX, GlState.scissorY, GlState.scissorWidth, GlState.scissorHeight);
            case GL11C.GL_DEPTH_RANGE -> {
                stretched = true;
                yield two(GlState.depthNear, GlState.depthFar);
            }

            case GL11C.GL_BLEND_SRC, GL14C.GL_BLEND_SRC_RGB -> one(GlState.blend[0][1]);
            case GL11C.GL_BLEND_DST, GL14C.GL_BLEND_DST_RGB -> one(GlState.blend[0][2]);
            case GL14C.GL_BLEND_SRC_ALPHA -> one(GlState.blend[0][3]);
            case GL14C.GL_BLEND_DST_ALPHA -> one(GlState.blend[0][4]);
            case GL20C.GL_BLEND_EQUATION_RGB -> one(GlState.blend[0][5]);
            case GL20C.GL_BLEND_EQUATION_ALPHA -> one(GlState.blend[0][6]);
            // GL_BLEND_COLOR, which older versions of LWJGL lack
            case 0x8005 -> color(GlState.blendColor);
            case GL11C.GL_LOGIC_OP_MODE -> one(GlState.logicOp);
            case GL11C.GL_COLOR_WRITEMASK -> four(GlState.colorMask[0] & 1, GlState.colorMask[0] >> 1 & 1, GlState.colorMask[0] >> 2 & 1, GlState.colorMask[0] >> 3 & 1);
            case GL11C.GL_COLOR_CLEAR_VALUE -> color(GlState.clearColor);
            case GL11C.GL_DEPTH_CLEAR_VALUE -> unit(GlState.clearDepth);
            case GL11C.GL_DEPTH_FUNC -> one(GlState.depthFunc);
            case GL11C.GL_DEPTH_WRITEMASK -> one(GlState.depthMask);
            case GL11C.GL_CULL_FACE_MODE -> one(GlState.cullMode);
            case GL11C.GL_FRONT_FACE -> one(GlState.frontFace);
            case GL11C.GL_POLYGON_MODE -> two(GlState.polygonMode, GlState.polygonMode);
            case GL11C.GL_POLYGON_OFFSET_FACTOR -> one(GlState.polygonOffsetFactor);
            case GL11C.GL_POLYGON_OFFSET_UNITS -> one(GlState.polygonOffsetUnits);
            case GL11C.GL_LINE_WIDTH -> one(GlState.lineWidth);
            case GL11C.GL_LINE_WIDTH_RANGE, GL12C.GL_ALIASED_LINE_WIDTH_RANGE -> two(1, Vk.wideLines ? Vk.maxLineWidth : 1);
            case GL11C.GL_LINE_WIDTH_GRANULARITY, GL11C.GL_POINT_SIZE_GRANULARITY -> one(0.125);
            case GL11C.GL_POINT_SIZE -> one(GlState.pointSize);
            case GL11C.GL_POINT_SIZE_RANGE -> two(1, Vk.maxPointSize);

            case GL11C.GL_STENCIL_FUNC -> one(GlState.stencilFunc);
            case GL11C.GL_STENCIL_REF -> one(GlState.stencilRef);
            case GL11C.GL_STENCIL_VALUE_MASK -> one(GlState.stencilMask);
            case GL11C.GL_STENCIL_WRITEMASK -> one(GlState.stencilWriteMask);
            case GL11C.GL_STENCIL_FAIL -> one(GlState.stencilFail);
            case GL11C.GL_STENCIL_PASS_DEPTH_FAIL -> one(GlState.stencilDepthFail);
            case GL11C.GL_STENCIL_PASS_DEPTH_PASS -> one(GlState.stencilPass);
            case GL20C.GL_STENCIL_BACK_FUNC -> one(GlState.stencilBackFunc);
            case GL20C.GL_STENCIL_BACK_REF -> one(GlState.stencilBackRef);
            case GL20C.GL_STENCIL_BACK_VALUE_MASK -> one(GlState.stencilBackMask);
            case GL20C.GL_STENCIL_BACK_WRITEMASK -> one(GlState.stencilBackWriteMask);
            case GL20C.GL_STENCIL_BACK_FAIL -> one(GlState.stencilBackFail);
            case GL20C.GL_STENCIL_BACK_PASS_DEPTH_FAIL -> one(GlState.stencilBackDepthFail);
            case GL20C.GL_STENCIL_BACK_PASS_DEPTH_PASS -> one(GlState.stencilBackPass);
            case GL11C.GL_STENCIL_CLEAR_VALUE -> one(GlState.clearStencil);

            case GL11C.GL_LINE_SMOOTH_HINT, GL11C.GL_POLYGON_SMOOTH_HINT, GL20C.GL_FRAGMENT_SHADER_DERIVATIVE_HINT -> one(GL11C.GL_DONT_CARE);
            case GL11C.GL_DOUBLEBUFFER -> one(1);
            case GL11C.GL_STEREO -> one(0);

            case GL13C.GL_ACTIVE_TEXTURE -> one(GL13C.GL_TEXTURE0 + GlState.activeTexture);
            case GL11C.GL_TEXTURE_BINDING_2D -> texture(GlState.T_2D);
            case GL11C.GL_TEXTURE_BINDING_1D -> texture(GlState.T_1D);
            case GL12C.GL_TEXTURE_BINDING_3D -> texture(GlState.T_3D);
            case GL13C.GL_TEXTURE_BINDING_CUBE_MAP -> texture(GlState.T_CUBE);
            case GL30C.GL_TEXTURE_BINDING_2D_ARRAY -> texture(GlState.T_2D_ARRAY);
            case GL31C.GL_TEXTURE_BINDING_BUFFER -> texture(GlState.T_BUFFER);
            case GL31C.GL_TEXTURE_BINDING_RECTANGLE -> texture(GlState.T_RECT);
            case GL33C.GL_SAMPLER_BINDING -> one(GlState.samplers[GlState.activeTexture] == null ? 0 : GlState.samplers[GlState.activeTexture].name);
            case GL20C.GL_CURRENT_PROGRAM -> one(GlState.program == null ? 0 : GlState.program.name);
            case GL30C.GL_VERTEX_ARRAY_BINDING -> one(GlState.vertexArray.name);
            case GL15C.GL_ARRAY_BUFFER_BINDING -> name(GlState.arrayBuffer);
            case GL15C.GL_ELEMENT_ARRAY_BUFFER_BINDING -> name(GlState.vertexArray.elementBuffer);
            case GL21C.GL_PIXEL_PACK_BUFFER_BINDING -> name(GlState.pixelPackBuffer);
            case GL21C.GL_PIXEL_UNPACK_BUFFER_BINDING -> name(GlState.pixelUnpackBuffer);
            case GL31C.GL_COPY_READ_BUFFER -> name(GlState.copyReadBuffer);
            case GL31C.GL_COPY_WRITE_BUFFER -> name(GlState.copyWriteBuffer);
            case GL31C.GL_UNIFORM_BUFFER_BINDING -> name(GlState.uniformBuffer);
            case GL31C.GL_TEXTURE_BUFFER -> name(GlState.textureBuffer);
            case GL40C.GL_DRAW_INDIRECT_BUFFER_BINDING -> name(GlState.drawIndirectBuffer);
            case GL43C.GL_DISPATCH_INDIRECT_BUFFER_BINDING -> name(GlState.dispatchIndirectBuffer);
            case GL43C.GL_SHADER_STORAGE_BUFFER_BINDING -> name(GlState.storageBuffer);
            case GL30C.GL_DRAW_FRAMEBUFFER_BINDING -> one(GlState.drawFramebuffer.name);
            case GL30C.GL_READ_FRAMEBUFFER_BINDING -> one(GlState.readFramebuffer.name);
            case GL30C.GL_RENDERBUFFER_BINDING -> one(GlFramebuffers.renderbuffer == null ? 0 : GlFramebuffers.renderbuffer.name);
            case GL11C.GL_DRAW_BUFFER -> one(drawBuffer(GlState.drawFramebuffer, 0));
            case GL11C.GL_READ_BUFFER -> one(readBuffer());
            case GL13C.GL_SAMPLES, GL13C.GL_SAMPLE_BUFFERS -> one(0);

            case GL11C.GL_MAX_TEXTURE_SIZE, GL13C.GL_MAX_CUBE_MAP_TEXTURE_SIZE, GL30C.GL_MAX_RENDERBUFFER_SIZE, GL31C.GL_MAX_RECTANGLE_TEXTURE_SIZE,
                    GL43C.GL_MAX_FRAMEBUFFER_WIDTH, GL43C.GL_MAX_FRAMEBUFFER_HEIGHT ->
                one(Vk.maxTextureSize);
            case GL11C.GL_MAX_VIEWPORT_DIMS -> two(Vk.maxTextureSize, Vk.maxTextureSize);
            case GL12C.GL_MAX_3D_TEXTURE_SIZE -> one(Vk.maxTextureSize3D);
            case GL30C.GL_MAX_ARRAY_TEXTURE_LAYERS -> one(Vk.maxTextureLayers);
            case GL31C.GL_MAX_TEXTURE_BUFFER_SIZE -> one(1 << 26);
            case GL46C.GL_MAX_TEXTURE_MAX_ANISOTROPY -> one(Math.max(Vk.maxAnisotropy, 1));
            case GL14C.GL_MAX_TEXTURE_LOD_BIAS -> one(15);
            case GL20C.GL_MAX_TEXTURE_IMAGE_UNITS, GL20C.GL_MAX_VERTEX_TEXTURE_IMAGE_UNITS, GL32C.GL_MAX_GEOMETRY_TEXTURE_IMAGE_UNITS -> one(16);
            case GL20C.GL_MAX_COMBINED_TEXTURE_IMAGE_UNITS -> one(GlState.UNITS);
            case GL20C.GL_MAX_VERTEX_ATTRIBS -> one(16);
            case GL20C.GL_MAX_VERTEX_UNIFORM_COMPONENTS, GL20C.GL_MAX_FRAGMENT_UNIFORM_COMPONENTS, GL32C.GL_MAX_GEOMETRY_UNIFORM_COMPONENTS -> one(4096);
            case GL32C.GL_MAX_VERTEX_OUTPUT_COMPONENTS, GL32C.GL_MAX_FRAGMENT_INPUT_COMPONENTS -> one(64);
            case GL20C.GL_MAX_DRAW_BUFFERS, GL30C.GL_MAX_COLOR_ATTACHMENTS -> one(Math.min(Vk.maxColorAttachments, GlFramebuffer.MAX_COLOR));
            case GL30C.GL_MAX_SAMPLES, GL32C.GL_MAX_COLOR_TEXTURE_SAMPLES, GL32C.GL_MAX_DEPTH_TEXTURE_SAMPLES, GL32C.GL_MAX_INTEGER_SAMPLES -> one(1);
            case GL12C.GL_MAX_ELEMENTS_VERTICES, GL12C.GL_MAX_ELEMENTS_INDICES -> one(1 << 20);
            case GL11C.GL_SUBPIXEL_BITS -> one(8);
            case GL31C.GL_MAX_UNIFORM_BUFFER_BINDINGS -> one(GlState.uniformBuffers.length);
            case GL31C.GL_MAX_VERTEX_UNIFORM_BLOCKS, GL31C.GL_MAX_FRAGMENT_UNIFORM_BLOCKS -> one(12);
            case GL31C.GL_MAX_COMBINED_UNIFORM_BLOCKS -> one(24);
            case GL31C.GL_MAX_UNIFORM_BLOCK_SIZE -> one(Vk.maxUniformBlockSize);
            case GL31C.GL_UNIFORM_BUFFER_OFFSET_ALIGNMENT -> one(Vk.minUniformAlignment);
            case GL43C.GL_MAX_SHADER_STORAGE_BLOCK_SIZE -> one(Vk.maxStorageBlockSize);
            case GL43C.GL_MAX_VERTEX_SHADER_STORAGE_BLOCKS, GL43C.GL_MAX_FRAGMENT_SHADER_STORAGE_BLOCKS, GL43C.GL_MAX_COMPUTE_SHADER_STORAGE_BLOCKS -> one(16);
            case GL43C.GL_MAX_COMPUTE_WORK_GROUP_INVOCATIONS -> one(Vk.maxComputeInvocations);
            case GL43C.GL_MAX_COMPUTE_SHARED_MEMORY_SIZE -> one(Vk.maxComputeSharedMemory);
            case GL42C.GL_MAX_IMAGE_UNITS -> one(GlState.IMAGE_UNITS);
            case GL43C.GL_MAX_SHADER_STORAGE_BUFFER_BINDINGS -> one(GlState.storageBuffers.length);
            case GL43C.GL_SHADER_STORAGE_BUFFER_OFFSET_ALIGNMENT -> one(Vk.minStorageAlignment);
            case GL32C.GL_MAX_SERVER_WAIT_TIMEOUT -> one(Integer.MAX_VALUE);
            case GL40C.GL_PATCH_VERTICES -> one(3);
            case GL42C.GL_MIN_MAP_BUFFER_ALIGNMENT -> one(64);
            case GL30C.GL_MAJOR_VERSION -> one(4);
            case GL30C.GL_MINOR_VERSION -> one(5);
            case GL30C.GL_NUM_EXTENSIONS -> one(GlSupport.EXTENSIONS.length);
            case GL30C.GL_CONTEXT_FLAGS -> one(0);
            case GL32C.GL_CONTEXT_PROFILE_MASK -> one(GL32C.GL_CONTEXT_CORE_PROFILE_BIT);
            case GL43C.GL_MAX_LABEL_LENGTH -> one(256);
            case GL43C.GL_MAX_DEBUG_MESSAGE_LENGTH -> one(4096);
            case GL43C.GL_MAX_DEBUG_LOGGED_MESSAGES, GL43C.GL_MAX_DEBUG_GROUP_STACK_DEPTH -> one(64);
            case GL43C.GL_DEBUG_LOGGED_MESSAGES, GL43C.GL_DEBUG_GROUP_STACK_DEPTH -> one(name == GL43C.GL_DEBUG_GROUP_STACK_DEPTH ? 1 : 0);
            case GL20C.GL_SHADING_LANGUAGE_VERSION, GL13C.GL_NUM_COMPRESSED_TEXTURE_FORMATS -> one(0);
            case GL13C.GL_COMPRESSED_TEXTURE_FORMATS -> 0;
            case GL31C.GL_PRIMITIVE_RESTART_INDEX -> one(GlState.primitiveRestartIndex);
            case GL30C.GL_CLAMP_READ_COLOR -> one(GL30C.GL_FIXED_ONLY);
            default -> {
                int store = PixelTransfer.storeIndex(name);
                if (store >= 0) yield one(PixelTransfer.STORE[store]);
                int output = name - GL20C.GL_DRAW_BUFFER0;
                if (output >= 0 && output < GlFramebuffer.MAX_COLOR) yield one(drawBuffer(GlState.drawFramebuffer, output));
                int before = GlState.error;
                GlState.error = 0;
                boolean on = GlRaster.glIsEnabled(name);
                boolean known = GlState.error == 0;
                GlState.error = before;
                if (known) yield one(on);
                GlState.fail(GL11C.GL_INVALID_ENUM);
                yield 0;
            }
        };
    }

    private static int fetch(int name, int index) {
        GlBuffer[] buffers;
        long[] ranges = null;
        switch (name) {
            case GL31C.GL_UNIFORM_BUFFER_BINDING -> buffers = GlState.uniformBuffers;
            case GL31C.GL_UNIFORM_BUFFER_START -> {
                buffers = GlState.uniformBuffers;
                ranges = GlState.uniformOffsets;
            }
            case GL31C.GL_UNIFORM_BUFFER_SIZE -> {
                buffers = GlState.uniformBuffers;
                ranges = GlState.uniformSizes;
            }
            case GL43C.GL_SHADER_STORAGE_BUFFER_BINDING -> buffers = GlState.storageBuffers;
            case GL43C.GL_SHADER_STORAGE_BUFFER_START -> {
                buffers = GlState.storageBuffers;
                ranges = GlState.storageOffsets;
            }
            case GL43C.GL_SHADER_STORAGE_BUFFER_SIZE -> {
                buffers = GlState.storageBuffers;
                ranges = GlState.storageSizes;
            }
            case GL33C.GL_SAMPLER_BINDING -> {
                stretched = false;
                GlSampler sampler = index < 0 || index >= GlState.UNITS ? null : GlState.samplers[index];
                return one(sampler == null ? 0 : sampler.name);
            }
            case GL43C.GL_MAX_COMPUTE_WORK_GROUP_COUNT, GL43C.GL_MAX_COMPUTE_WORK_GROUP_SIZE -> {
                stretched = false;
                return index < 0 || index > 2 ? 0 : one(name == GL43C.GL_MAX_COMPUTE_WORK_GROUP_COUNT ? Vk.maxComputeGroupCount[index] : Vk.maxComputeGroupSize[index]);
            }
            default -> {
                return fetch(name);
            }
        }
        stretched = false;
        if (index < 0 || index >= buffers.length) {
            GlState.fail(GL11C.GL_INVALID_VALUE);
            return 0;
        }
        return ranges == null ? name(buffers[index]) : one((double) ranges[index]);
    }

    public static void nglGetVertexAttribIiv(int index, int name, long out) {
        GlArrays.nglGetVertexAttribiv(index, name, out);
    }

    public static void nglGetVertexAttribIuiv(int index, int name, long out) {
        GlArrays.nglGetVertexAttribiv(index, name, out);
    }
}
