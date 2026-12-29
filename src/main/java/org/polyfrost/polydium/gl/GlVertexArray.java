package org.polyfrost.polydium.gl;

import org.jspecify.annotations.Nullable;

/**
 * Vertex array object: attributes that read from buffer bindings, as in OpenGL 4.3.
 */
final class GlVertexArray {
    static final int ATTRIBUTES = 16;

    final int name;
    /**
     * Bit per attribute.
     */
    int enabled;
    final int[] size = new int[ATTRIBUTES], type = new int[ATTRIBUTES], relativeOffset = new int[ATTRIBUTES], binding = new int[ATTRIBUTES];
    final boolean[] normalized = new boolean[ATTRIBUTES], integer = new boolean[ATTRIBUTES];

    final @Nullable GlBuffer[] buffer = new GlBuffer[ATTRIBUTES];
    final long[] offset = new long[ATTRIBUTES];
    final int[] stride = new int[ATTRIBUTES], divisor = new int[ATTRIBUTES];
    /**
     * Stride as glVertexAttribPointer got it, where 0 means tightly packed.
     */
    final int[] givenStride = new int[ATTRIBUTES];

    @Nullable
    GlBuffer elementBuffer;

    void bind(int binding, @Nullable GlBuffer next) {
        buffer[binding] = GlBuffers.hold(buffer[binding], next);
    }

    void bindElements(@Nullable GlBuffer next) {
        elementBuffer = GlBuffers.hold(elementBuffer, next);
    }

    GlVertexArray(int name) {
        this.name = name;
        for (int i = 0; i < ATTRIBUTES; i++) {
            size[i] = 4;
            type[i] = 0x1406;
            binding[i] = i;
            stride[i] = 16;
        }
    }
}
