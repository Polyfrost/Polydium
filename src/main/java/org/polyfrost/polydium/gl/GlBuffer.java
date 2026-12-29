package org.polyfrost.polydium.gl;

/**
 * A GL buffer object. Its storage moves: glBufferData gives it a new range, so draws already recorded keep the old one.
 */
final class GlBuffer {
    final int name;
    long vkBuffer;
    long offset;
    long size;
    /**
     * Host address of byte 0, or 0 when the memory is not host visible.
     */
    long mapped;
    /**
     * VMA allocation owned by this object, or 0 when the range belongs to someone else.
     */
    long allocation;
    int usage;
    /**
     * Bindings of vertex arrays to this buffer. They keep its storage after its name is gone.
     */
    int holders;
    boolean deleted;
    /**
     * Bumped every time vkBuffer or offset changes, so cached bindings notice.
     */
    int version;
    /**
     * Last submission serial whose commands read or wrote this storage.
     */
    long lastUsed;
    /**
     * Client mapping handed out by glMapBuffer, or 0.
     */
    long clientMap;
    long mapOffset;
    long mapLength;
    int mapAccess;
    boolean immutable;
    /**
     * Bytes of the storage range, at least {@link #size}.
     */
    long capacity;
    /**
     * Serial of the last transfer recorded in the upload command buffer.
     */
    long uploadSerial;
    /**
     * Serial of the last GPU write, 0 when only the CPU wrote.
     */
    long gpuWritten;
    boolean hostCached;
    /**
     * Whether the storage belongs to the backend, which uses it in ways the layer doesn't know of.
     */
    boolean shared;

    GlBuffer(int name) {
        this.name = name;
    }
}
