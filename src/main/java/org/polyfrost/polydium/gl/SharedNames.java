package org.polyfrost.polydium.gl;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import org.jspecify.annotations.Nullable;

/**
 * OpenGL names of Minecraft's own textures and buffers, far above what glGenTextures returns. Works without loading the translation
 * layer.
 */
public final class SharedNames {
    static final int FIRST = 1 << 30;

    private static final Int2ObjectOpenHashMap<Object> TEXTURES = new Int2ObjectOpenHashMap<>();
    private static final IntOpenHashSet USED = new IntOpenHashSet();
    private static final Int2ObjectOpenHashMap<Object> BUFFERS = new Int2ObjectOpenHashMap<>();
    private static final IntOpenHashSet USED_BUFFERS = new IntOpenHashSet();
    private static int next = FIRST;

    private SharedNames() {
    }

    public static synchronized int next() {
        return next++;
    }

    public static void put(int name, Object texture) {
        TEXTURES.put(name, texture);
    }

    /**
     * Forgets a texture. True when the translation layer has something to clean up for it.
     */
    public static boolean remove(int name) {
        TEXTURES.remove(name);
        return USED.remove(name);
    }

    static @Nullable Object use(int name) {
        Object texture = TEXTURES.get(name);
        if (texture != null) USED.add(name);
        return texture;
    }

    // buffers may come and go on any thread
    public static synchronized void putBuffer(int name, Object buffer) {
        BUFFERS.put(name, buffer);
    }

    /**
     * Forgets a buffer. True when the translation layer has something to clean up for it.
     */
    public static synchronized boolean removeBuffer(int name) {
        BUFFERS.remove(name);
        return USED_BUFFERS.remove(name);
    }

    static synchronized @Nullable Object useBuffer(int name) {
        Object buffer = BUFFERS.get(name);
        if (buffer != null) USED_BUFFERS.add(name);
        return buffer;
    }
}
