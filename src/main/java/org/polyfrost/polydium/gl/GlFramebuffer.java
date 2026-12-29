package org.polyfrost.polydium.gl;

import org.jspecify.annotations.Nullable;

/**
 * Framebuffer object.
 */
final class GlFramebuffer {
    static final int MAX_COLOR = 8;

    final int name;
    final @Nullable GlTexture[] color = new GlTexture[MAX_COLOR];
    final int[] colorLevel = new int[MAX_COLOR];
    final int[] colorLayer = new int[MAX_COLOR];
    @Nullable
    GlTexture depth;
    int depthLevel;
    @Nullable
    GlTexture stencil;
    /**
     * GL draw buffers: attachment index per fragment output, -1 for GL_NONE.
     */
    final int[] drawBuffers = {0, -1, -1, -1, -1, -1, -1, -1};
    int drawBufferCount = 1;
    int readBuffer;
    /**
     * Set when attachments or draw buffers change.
     */
    boolean dirty = true;
    /**
     * Interned id of the attachment formats, part of the pipeline key.
     */
    int formatId;
    int width;
    int height;

    int depthLayer;
    /**
     * Bumped with {@link #dirty}; a pass is only continued while this stays the same.
     */
    int version;
    /**
     * {@link GlFramebuffers#storageVersion} the cached fields were computed for.
     */
    int storageVersion;

    GlFramebuffer(int name) {
        this.name = name;
    }
}
