package org.polyfrost.polydium.gl;

import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.Arrays;
import org.joml.Vector4fc;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL13C;
import org.lwjgl.opengl.GL14C;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL31C;
import org.lwjgl.opengl.GL32C;
import org.lwjgl.opengl.GL43C;

/**
 * Render state setters: enables, blending, depth, stencil, rasterization.
 */
public final class GlRaster {
    private static final int ENABLED = 0, SRC_RGB = 1, DST_RGB = 2, SRC_ALPHA = 3, DST_ALPHA = 4, EQUATION_RGB = 5, EQUATION_ALPHA = 6;

    /**
     * Enables that change nothing here but can be asked for, bit per {@link #otherBit}. Dithering and multisampling start on.
     */
    private static int others = 1 | 2;

    private GlRaster() {
    }

    static void clearValues(@Nullable Vector4fc color, double depth) {
        if (color != null) glClearColor(color.x(), color.y(), color.z(), color.w());
        if (!Double.isNaN(depth)) glClearDepth(depth);
    }

    static void cleared(@Nullable Vector4fc color, double depth) {
        clearValues(color, depth);
        Host.resetClearState();
        Host.unbindFramebuffer();
    }

    static void beginPass(GpuTextureView color, @Nullable GpuTexture depth, int width, int height) {
        Host.bindFramebuffer(color, depth);
        glViewport(0, 0, width, height);
    }

    /**
     * Minecraft's OpenGL backend goes through GlStateManager, whose cache has to see these too.
     */
    static void afterPass(int width, int height) {
        Host.unbindFramebuffer();
        glViewport(0, 0, width, height);
    }

    public static void glEnable(int cap) {
        set(cap, true);
    }

    public static void glDisable(int cap) {
        set(cap, false);
    }

    public static void glEnablei(int cap, int index) {
        if (cap == GL11C.GL_BLEND) blend(index, index + 1, true);
        else if (index == 0) set(cap, true);
    }

    public static void glDisablei(int cap, int index) {
        if (cap == GL11C.GL_BLEND) blend(index, index + 1, false);
        else if (index == 0) set(cap, false);
    }

    public static boolean glIsEnabledi(int cap, int index) {
        return (cap == GL11C.GL_BLEND && index > 0 && index < GlFramebuffer.MAX_COLOR) ? GlState.blend[index][ENABLED] != 0 : glIsEnabled(cap);
    }

    private static void blend(int from, int to, boolean on) {
        for (int i = from; i < to && i >= 0 && i < GlFramebuffer.MAX_COLOR; i++) store(i, ENABLED, on ? 1 : 0);
    }

    private static void store(int buffer, int field, int value) {
        int[] state = GlState.blend[buffer];
        if (state[field] == value) return;
        state[field] = value;
        GlState.dirty |= Dirty.PIPELINE;
    }

    private static void set(int cap, boolean on) {
        int changed = 0;
        switch (cap) {
            case GL11C.GL_BLEND -> blend(0, GlFramebuffer.MAX_COLOR, on);
            case GL11C.GL_DEPTH_TEST -> {
                if (GlState.depthTest != on) changed = Dirty.PIPELINE;
                GlState.depthTest = on;
            }
            case GL11C.GL_CULL_FACE -> {
                if (GlState.cullFace != on) changed = Dirty.PIPELINE;
                GlState.cullFace = on;
            }
            case GL11C.GL_SCISSOR_TEST -> {
                if (GlState.scissorTest != on) changed = Dirty.VIEWPORT;
                GlState.scissorTest = on;
            }
            case GL11C.GL_STENCIL_TEST -> {
                if (GlState.stencilTest != on) changed = Dirty.PIPELINE;
                GlState.stencilTest = on;
            }
            case GL11C.GL_POLYGON_OFFSET_FILL -> {
                if (GlState.polygonOffsetFill != on) changed = Dirty.DYNAMIC;
                GlState.polygonOffsetFill = on;
            }
            case GL11C.GL_POLYGON_OFFSET_LINE -> {
                if (GlState.polygonOffsetLine != on) changed = Dirty.DYNAMIC;
                GlState.polygonOffsetLine = on;
            }
            case GL11C.GL_COLOR_LOGIC_OP -> {
                if (GlState.colorLogicOp != on) changed = Dirty.PIPELINE;
                GlState.colorLogicOp = on;
            }
            case GL32C.GL_DEPTH_CLAMP -> {
                if (GlState.depthClamp != on) changed = Dirty.PIPELINE;
                GlState.depthClamp = on;
            }
            case GL30C.GL_FRAMEBUFFER_SRGB -> {
                // makes every framebuffer check the formats that it renders to
                if (GlState.framebufferSrgb != on) GlFramebuffers.storageVersion++;
                GlState.framebufferSrgb = on;
            }
            case GL31C.GL_PRIMITIVE_RESTART -> GlState.primitiveRestart = on;
            case GL43C.GL_PRIMITIVE_RESTART_FIXED_INDEX -> GlState.primitiveRestartFixedIndex = on;
            default -> {
                int bit = otherBit(cap);
                if (bit == 0) GlState.fail(GL11C.GL_INVALID_ENUM);
                others = on ? others | bit : others & ~bit;
            }
        }
        GlState.dirty |= changed;
    }

    private static int otherBit(int cap) {
        return switch (cap) {
            case GL11C.GL_DITHER -> 1;
            case GL13C.GL_MULTISAMPLE -> 2;
            case GL11C.GL_POLYGON_SMOOTH -> 4;
            case GL11C.GL_LINE_SMOOTH -> 8;
            case GL11C.GL_POLYGON_OFFSET_POINT -> 16;
            case GL13C.GL_SAMPLE_ALPHA_TO_COVERAGE -> 32;
            case GL13C.GL_SAMPLE_ALPHA_TO_ONE -> 64;
            case GL13C.GL_SAMPLE_COVERAGE -> 128;
            case GL20C.GL_VERTEX_PROGRAM_POINT_SIZE -> 256;
            case GL32C.GL_TEXTURE_CUBE_MAP_SEAMLESS -> 512;
            case GL43C.GL_DEBUG_OUTPUT -> 1024;
            case GL43C.GL_DEBUG_OUTPUT_SYNCHRONOUS -> 2048;
            case GL30C.GL_RASTERIZER_DISCARD -> 4096;
            case GL32C.GL_SAMPLE_MASK -> 8192;
            default -> cap >= GL30C.GL_CLIP_DISTANCE0 && cap < GL30C.GL_CLIP_DISTANCE0 + 8 ? 1 << (16 + cap - GL30C.GL_CLIP_DISTANCE0) : 0;
        };
    }

    public static boolean glIsEnabled(int cap) {
        return switch (cap) {
            case GL11C.GL_BLEND -> GlState.blend[0][ENABLED] != 0;
            case GL11C.GL_DEPTH_TEST -> GlState.depthTest;
            case GL11C.GL_CULL_FACE -> GlState.cullFace;
            case GL11C.GL_SCISSOR_TEST -> GlState.scissorTest;
            case GL11C.GL_STENCIL_TEST -> GlState.stencilTest;
            case GL11C.GL_POLYGON_OFFSET_FILL -> GlState.polygonOffsetFill;
            case GL11C.GL_POLYGON_OFFSET_LINE -> GlState.polygonOffsetLine;
            case GL11C.GL_COLOR_LOGIC_OP -> GlState.colorLogicOp;
            case GL32C.GL_DEPTH_CLAMP -> GlState.depthClamp;
            case GL30C.GL_FRAMEBUFFER_SRGB -> GlState.framebufferSrgb;
            case GL31C.GL_PRIMITIVE_RESTART -> GlState.primitiveRestart;
            case GL43C.GL_PRIMITIVE_RESTART_FIXED_INDEX -> GlState.primitiveRestartFixedIndex;
            default -> {
                int bit = otherBit(cap);
                if (bit == 0) GlState.fail(GL11C.GL_INVALID_ENUM);
                yield (others & bit) != 0;
            }
        };
    }

    private static void factors(int from, int to, int srcRgb, int dstRgb, int srcAlpha, int dstAlpha) {
        for (int i = from; i < to && i >= 0 && i < GlFramebuffer.MAX_COLOR; i++) {
            store(i, SRC_RGB, srcRgb);
            store(i, DST_RGB, dstRgb);
            store(i, SRC_ALPHA, srcAlpha);
            store(i, DST_ALPHA, dstAlpha);
        }
    }

    public static void glBlendFunc(int source, int destination) {
        glBlendFuncSeparate(source, destination, source, destination);
    }

    public static void glBlendFuncSeparate(int srcRgb, int dstRgb, int srcAlpha, int dstAlpha) {
        factors(0, GlFramebuffer.MAX_COLOR, srcRgb, dstRgb, srcAlpha, dstAlpha);
    }

    public static void glBlendFunci(int buffer, int source, int destination) {
        factors(buffer, buffer + 1, source, destination, source, destination);
    }

    public static void glBlendFuncSeparatei(int buffer, int srcRgb, int dstRgb, int srcAlpha, int dstAlpha) {
        factors(buffer, buffer + 1, srcRgb, dstRgb, srcAlpha, dstAlpha);
    }

    private static void equations(int from, int to, int rgb, int alpha) {
        if (!validEquation(rgb) || !validEquation(alpha)) {
            GlState.fail(GL11C.GL_INVALID_ENUM);
            return;
        }
        for (int i = from; i < to && i >= 0 && i < GlFramebuffer.MAX_COLOR; i++) {
            store(i, EQUATION_RGB, rgb);
            store(i, EQUATION_ALPHA, alpha);
        }
    }

    private static boolean validEquation(int mode) {
        return (mode >= GL14C.GL_FUNC_ADD && mode <= GL14C.GL_MAX) || mode == GL14C.GL_FUNC_SUBTRACT || mode == GL14C.GL_FUNC_REVERSE_SUBTRACT;
    }

    public static void glBlendEquation(int mode) {
        equations(0, GlFramebuffer.MAX_COLOR, mode, mode);
    }

    public static void glBlendEquationSeparate(int rgb, int alpha) {
        equations(0, GlFramebuffer.MAX_COLOR, rgb, alpha);
    }

    public static void glBlendEquationi(int buffer, int mode) {
        equations(buffer, buffer + 1, mode, mode);
    }

    public static void glBlendEquationSeparatei(int buffer, int rgb, int alpha) {
        equations(buffer, buffer + 1, rgb, alpha);
    }

    public static void glBlendColor(float r, float g, float b, float a) {
        GlState.blendColor[0] = r;
        GlState.blendColor[1] = g;
        GlState.blendColor[2] = b;
        GlState.blendColor[3] = a;
        GlState.dirty |= Dirty.DYNAMIC;
    }

    private static boolean validCompare(int func) {
        if (func >= GL11C.GL_NEVER && func <= GL11C.GL_ALWAYS) return true;
        GlState.fail(GL11C.GL_INVALID_ENUM);
        return false;
    }

    public static void glDepthFunc(int func) {
        if (GlState.depthFunc == func || !validCompare(func)) return;
        GlState.depthFunc = func;
        GlState.dirty |= Dirty.PIPELINE;
    }

    public static void glDepthMask(boolean on) {
        if (GlState.depthMask == on) return;
        GlState.depthMask = on;
        GlState.dirty |= Dirty.PIPELINE;
    }

    public static void glDepthRange(double near, double far) {
        GlState.depthNear = (float) Math.clamp(near, 0.0, 1.0);
        GlState.depthFar = (float) Math.clamp(far, 0.0, 1.0);
        GlState.dirty |= Dirty.VIEWPORT;
    }

    public static void glDepthRangef(float near, float far) {
        glDepthRange(near, far);
    }

    public static void glCullFace(int mode) {
        if (GlState.cullMode == mode) return;
        if (mode != GL11C.GL_FRONT && mode != GL11C.GL_BACK && mode != GL11C.GL_FRONT_AND_BACK) {
            GlState.fail(GL11C.GL_INVALID_ENUM);
            return;
        }
        GlState.cullMode = mode;
        GlState.dirty |= Dirty.PIPELINE;
    }

    public static void glFrontFace(int mode) {
        if (GlState.frontFace == mode) return;
        if (mode != GL11C.GL_CW && mode != GL11C.GL_CCW) {
            GlState.fail(GL11C.GL_INVALID_ENUM);
            return;
        }
        GlState.frontFace = mode;
        GlState.dirty |= Dirty.PIPELINE;
    }

    public static void glPolygonMode(int face, int mode) {
        // the core profile only takes GL_FRONT_AND_BACK
        if (face != GL11C.GL_FRONT_AND_BACK || mode < GL11C.GL_POINT || mode > GL11C.GL_FILL) {
            GlState.fail(GL11C.GL_INVALID_ENUM);
            return;
        }
        if (GlState.polygonMode == mode) return;
        GlState.polygonMode = mode;
        GlState.dirty |= Dirty.PIPELINE | Dirty.DYNAMIC;
    }

    public static void glPolygonOffset(float factor, float units) {
        GlState.polygonOffsetFactor = factor;
        GlState.polygonOffsetUnits = units;
        GlState.dirty |= Dirty.DYNAMIC;
    }

    public static void glPolygonOffsetClamp(float factor, float units, float clamp) {
        glPolygonOffset(factor, units);
    }

    public static void glStencilFunc(int func, int reference, int mask) {
        glStencilFuncSeparate(GL11C.GL_FRONT_AND_BACK, func, reference, mask);
    }

    public static void glStencilFuncSeparate(int face, int func, int reference, int mask) {
        if (!validCompare(func)) return;
        if (face != GL11C.GL_BACK) {
            GlState.stencilFunc = func;
            GlState.stencilRef = reference;
            GlState.stencilMask = mask;
        }
        if (face != GL11C.GL_FRONT) {
            GlState.stencilBackFunc = func;
            GlState.stencilBackRef = reference;
            GlState.stencilBackMask = mask;
        }
        GlState.dirty |= Dirty.PIPELINE | Dirty.DYNAMIC;
    }

    public static void glStencilOp(int fail, int depthFail, int pass) {
        glStencilOpSeparate(GL11C.GL_FRONT_AND_BACK, fail, depthFail, pass);
    }

    public static void glStencilOpSeparate(int face, int fail, int depthFail, int pass) {
        if (face != GL11C.GL_BACK) {
            GlState.stencilFail = fail;
            GlState.stencilDepthFail = depthFail;
            GlState.stencilPass = pass;
        }
        if (face != GL11C.GL_FRONT) {
            GlState.stencilBackFail = fail;
            GlState.stencilBackDepthFail = depthFail;
            GlState.stencilBackPass = pass;
        }
        GlState.dirty |= Dirty.PIPELINE;
    }

    public static void glStencilMask(int mask) {
        glStencilMaskSeparate(GL11C.GL_FRONT_AND_BACK, mask);
    }

    public static void glStencilMaskSeparate(int face, int mask) {
        if (face != GL11C.GL_BACK) GlState.stencilWriteMask = mask;
        if (face != GL11C.GL_FRONT) GlState.stencilBackWriteMask = mask;
        GlState.dirty |= Dirty.DYNAMIC;
    }

    public static void glColorMask(boolean r, boolean g, boolean b, boolean a) {
        int mask = (r ? 1 : 0) | (g ? 2 : 0) | (b ? 4 : 0) | (a ? 8 : 0);
        Arrays.fill(GlState.colorMask, mask);
        GlState.dirty |= Dirty.PIPELINE;
    }

    public static void glColorMaski(int buffer, boolean r, boolean g, boolean b, boolean a) {
        if (buffer < 0 || buffer >= GlFramebuffer.MAX_COLOR) {
            GlState.fail(GL11C.GL_INVALID_VALUE);
            return;
        }
        GlState.colorMask[buffer] = (r ? 1 : 0) | (g ? 2 : 0) | (b ? 4 : 0) | (a ? 8 : 0);
        GlState.dirty |= Dirty.PIPELINE;
    }

    public static void glLogicOp(int op) {
        if (op < GL11C.GL_CLEAR || op > GL11C.GL_SET) {
            GlState.fail(GL11C.GL_INVALID_ENUM);
            return;
        }
        GlState.logicOp = op;
        GlState.dirty |= Dirty.PIPELINE;
    }

    public static void glViewport(int x, int y, int width, int height) {
        if (GlState.viewportX == x && GlState.viewportY == y && GlState.viewportWidth == width && GlState.viewportHeight == height) return;
        if (width < 0 || height < 0) {
            GlState.fail(GL11C.GL_INVALID_VALUE);
            return;
        }
        GlState.viewportX = x;
        GlState.viewportY = y;
        GlState.viewportWidth = width;
        GlState.viewportHeight = height;
        GlState.dirty |= Dirty.VIEWPORT;
    }

    public static void glViewportIndexedf(int index, float x, float y, float width, float height) {
        if (index == 0) glViewport((int) x, (int) y, (int) width, (int) height);
    }

    public static void glScissor(int x, int y, int width, int height) {
        if (GlState.scissorX == x && GlState.scissorY == y && GlState.scissorWidth == width && GlState.scissorHeight == height) return;
        if (width < 0 || height < 0) {
            GlState.fail(GL11C.GL_INVALID_VALUE);
            return;
        }
        GlState.scissorX = x;
        GlState.scissorY = y;
        GlState.scissorWidth = width;
        GlState.scissorHeight = height;
        GlState.dirty |= Dirty.VIEWPORT;
    }

    public static void glScissorIndexed(int index, int x, int y, int width, int height) {
        if (index == 0) glScissor(x, y, width, height);
    }

    public static void glLineWidth(float width) {
        if (!(width > 0f)) {
            GlState.fail(GL11C.GL_INVALID_VALUE);
            return;
        }
        GlState.lineWidth = width;
        GlState.dirty |= Dirty.DYNAMIC;
    }

    public static void glPointSize(float size) {
        if (!(size > 0f)) {
            GlState.fail(GL11C.GL_INVALID_VALUE);
            return;
        }
        GlState.pointSize = size;
        GlState.dirty |= Dirty.PIPELINE;
    }

    public static void glPointParameterf(int name, float value) {
    }

    public static void glPointParameteri(int name, int value) {
    }

    public static void glHint(int target, int mode) {
    }

    // shortcut: flat inputs always come from the first vertex, as Vulkan does it; add VK_EXT_provoking_vertex when a mod depends on the last
    public static void glProvokingVertex(int mode) {
    }

    public static void glPrimitiveRestartIndex(int index) {
        GlState.primitiveRestartIndex = index;
    }

    public static void glSampleCoverage(float value, boolean invert) {
    }

    public static void glMinSampleShading(float value) {
    }

    public static void glSampleMaski(int index, int mask) {
    }

    public static void glClampColor(int target, int clamp) {
    }

    public static void glClearColor(float r, float g, float b, float a) {
        GlState.clearColor[0] = r;
        GlState.clearColor[1] = g;
        GlState.clearColor[2] = b;
        GlState.clearColor[3] = a;
    }

    public static void glClearDepth(double depth) {
        GlState.clearDepth = (float) Math.clamp(depth, 0.0, 1.0);
    }

    public static void glClearDepthf(float depth) {
        glClearDepth(depth);
    }

    public static void glClearStencil(int value) {
        GlState.clearStencil = value;
    }
}
