package org.polyfrost.polydium.gl;

/**
 * Bits of {@link GlState#dirty}: what the next draw has to send to Vulkan again.
 */
final class Dirty {
    static final int PROGRAM = 1;
    /**
     * State baked into the pipeline.
     */
    static final int PIPELINE = 1 << 1;
    /**
     * Vertex array, its buffers, or constant attributes.
     */
    static final int VERTEX = 1 << 2;
    /**
     * Bound textures, samplers, images, uniform, storage or texel buffers.
     */
    static final int DESCRIPTORS = 1 << 3;
    /**
     * Values of plain uniforms.
     */
    static final int CONSTANTS = 1 << 4;
    /**
     * Viewport and scissor.
     */
    static final int VIEWPORT = 1 << 5;
    /**
     * Other dynamic state: depth bias, line width, blend color, stencil masks and reference.
     */
    static final int DYNAMIC = 1 << 6;
    static final int FRAMEBUFFER = 1 << 7;
    static final int ALL = -1;

    private Dirty() {
    }
}
