package org.polyfrost.polydium.client.perf;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

import java.nio.ByteBuffer;

/** The bytes last uploaded for each loose uniform of one GL program. Render thread only. */
public final class IrisUniformMemo {
    private final Object2ObjectOpenHashMap<String, int[]> uploaded = new Object2ObjectOpenHashMap<>();

    /** Returns whether the value differs from the last upload, and remembers it. */
    public boolean changed(String name, ByteBuffer data, int offset, int size) {
        if (offset + size > data.limit()) {
            this.uploaded.remove(name);
            return true;
        }
        int length = size >> 2;
        int[] last = this.uploaded.get(name);
        boolean changed = last == null || last.length != length;
        if (changed) {
            last = new int[length];
            this.uploaded.put(name, last);
        }
        for (int i = 0; i < length; i++) {
            int value = data.getInt(offset + (i << 2));
            if (value != last[i]) {
                last[i] = value;
                changed = true;
            }
        }
        return changed;
    }
}
