package org.polyfrost.polydium.gl;

import org.jspecify.annotations.Nullable;

/**
 * The GL context. The render thread owns it, so everything is a plain static: reads and writes inline into callers.
 * Setters live in the entry classes; they compare first and only then write and set {@link #dirty}.
 */
final class GlState {
    static final int UNITS = 32, IMAGE_UNITS = 8, UNIFORM_BINDINGS = 84, STORAGE_BINDINGS = 32;
    /**
     * Texture target slots per unit.
     */
    static final int T_2D = 0, T_1D = 1, T_3D = 2, T_CUBE = 3, T_2D_ARRAY = 4, T_BUFFER = 5, T_RECT = 6, TARGETS = 7;

    static int dirty = Dirty.ALL;
    static int error;

    static @Nullable GlProgram program;
    static final GlVertexArray defaultVertexArray = new GlVertexArray(0);
    static GlVertexArray vertexArray = defaultVertexArray;
    static @Nullable GlBuffer arrayBuffer, pixelPackBuffer, pixelUnpackBuffer, copyReadBuffer, copyWriteBuffer;
    static @Nullable GlBuffer drawIndirectBuffer, dispatchIndirectBuffer, parameterBuffer, uniformBuffer, storageBuffer, textureBuffer, queryBuffer;
    static final @Nullable GlBuffer[] uniformBuffers = new GlBuffer[UNIFORM_BINDINGS], storageBuffers = new GlBuffer[STORAGE_BINDINGS];
    static final long[] uniformOffsets = new long[UNIFORM_BINDINGS], uniformSizes = new long[UNIFORM_BINDINGS];
    static final long[] storageOffsets = new long[STORAGE_BINDINGS], storageSizes = new long[STORAGE_BINDINGS];

    static final GlFramebuffer defaultFramebuffer = new GlFramebuffer(0);
    static GlFramebuffer drawFramebuffer = defaultFramebuffer;
    static GlFramebuffer readFramebuffer = defaultFramebuffer;

    static int activeTexture;
    /**
     * Index {@code unit * TARGETS + slot}.
     */
    static final @Nullable GlTexture[] textures = new GlTexture[UNITS * TARGETS];
    static final @Nullable GlSampler[] samplers = new GlSampler[UNITS];
    static final @Nullable GlTexture[] images = new GlTexture[IMAGE_UNITS];
    static final int[] imageLevels = new int[IMAGE_UNITS], imageFormats = new int[IMAGE_UNITS];
    /**
     * Layer of each image unit, -1 for all of them.
     */
    static final int[] imageLayers = new int[IMAGE_UNITS];

    // baked into pipelines
    /**
     * Blend state per draw buffer: enabled, then source and destination factors for color and alpha, then both equations.
     */
    static final int[][] blend = new int[GlFramebuffer.MAX_COLOR][];
    /**
     * Per draw buffer, bits RGBA = 1, 2, 4, 8 as in VkColorComponentFlagBits.
     */
    static final int[] colorMask = new int[GlFramebuffer.MAX_COLOR];
    static boolean colorLogicOp;
    static int logicOp = 0x1503;
    static int polygonMode = 0x1B02;
    static boolean depthTest, depthClamp, framebufferSrgb;
    static boolean depthMask = true;
    static int depthFunc = 0x0201;
    static boolean cullFace;
    static int cullMode = 0x0405;
    static int frontFace = 0x0901;
    static boolean stencilTest;
    static int stencilFunc = 0x0207, stencilFail = 0x1E00, stencilDepthFail = 0x1E00, stencilPass = 0x1E00;
    static int stencilBackFunc = 0x0207, stencilBackFail = 0x1E00, stencilBackDepthFail = 0x1E00, stencilBackPass = 0x1E00;
    static float pointSize = 1f;

    // dynamic
    static int stencilRef, stencilMask = -1, stencilWriteMask = -1, stencilBackRef, stencilBackMask = -1, stencilBackWriteMask = -1;
    static final float[] blendColor = new float[4];
    static boolean polygonOffsetFill, polygonOffsetLine;
    static float polygonOffsetFactor, polygonOffsetUnits;
    static float lineWidth = 1f;
    static int viewportX, viewportY, viewportWidth, viewportHeight;
    static float depthNear, depthFar = 1f;
    static boolean scissorTest;
    static int scissorX, scissorY, scissorWidth, scissorHeight;

    static final float[] clearColor = new float[4];
    static float clearDepth = 1f;
    static int clearStencil;

    static boolean primitiveRestart, primitiveRestartFixedIndex;
    static int primitiveRestartIndex;

    /**
     * What disabled vertex arrays read as, four raw values per attribute.
     */
    static final int[] constantAttributes = new int[GlVertexArray.ATTRIBUTES * 4];

    static {
        for (int i = 0; i < GlFramebuffer.MAX_COLOR; i++) {
            blend[i] = new int[]{0, 1, 0, 1, 0, 0x8006, 0x8006};
            colorMask[i] = 15;
        }
        for (int i = 0; i < GlVertexArray.ATTRIBUTES; i++) constantAttributes[i * 4 + 3] = Float.floatToRawIntBits(1f);
        PendingGl.load();
    }

    private GlState() {
    }

    /**
     * GL keeps the first error until it is read.
     */
    static void fail(int code) {
        if (error == 0) error = code;
    }

    /**
     * Called when nothing that was bound to the command buffer can be relied on any more.
     */
    static void invalidate() {
        dirty = Dirty.ALL;
    }
}
