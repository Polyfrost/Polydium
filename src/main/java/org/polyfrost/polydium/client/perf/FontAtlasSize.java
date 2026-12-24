package org.polyfrost.polydium.client.perf;

import net.minecraft.util.Mth;

public final class FontAtlasSize {
    private static final int BASE = 256;
    private static final int MAX_DOUBLINGS = 8;

    public static int limit = Integer.MAX_VALUE;

    private FontAtlasSize() {
    }

    public static int limitFor(int textureIndex, int glyphWidth, int glyphHeight) {
        int size = BASE << Math.min(textureIndex, MAX_DOUBLINGS);
        return Math.max(size, Mth.smallestEncompassingPowerOfTwo(Math.max(glyphWidth, glyphHeight)));
    }
}
