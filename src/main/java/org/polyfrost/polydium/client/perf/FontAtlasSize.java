package org.polyfrost.polydium.client.perf;

/** Picks a small font texture for a font set when every glyph the set can show fits with room to spare, so its text does not spread over more textures. */
public final class FontAtlasSize {
    public static final int UNLIMITED = Integer.MAX_VALUE;
    private static final int[] SIZES = {256, 512};

    public static int limit = UNLIMITED;

    /** The last added glyph's kind no longer fits a small texture, so more glyphs of that kind change nothing. */
    public boolean full;
    private final long[] area = new long[2];
    private final int[] longest = new int[2];

    public interface Holder {
        void polydium$setAtlasSize(FontAtlasSize size);
    }

    public FontAtlasSize() {
        // Vanilla puts its missing and white glyphs in every font set
        add(5, 8, true);
        add(5, 8, true);
    }

    public void add(int width, int height, boolean colored) {
        int kind = colored ? 0 : 1;
        area[kind] += (width + 1L) * (height + 1L);
        longest[kind] = Math.max(longest[kind], Math.max(width, height));
        full = sizeFor(kind, 0) == UNLIMITED;
    }

    /** Vanilla always opens a coloured texture first, so greyscale glyphs start in the second one. Any other texture means the set did not fit after all. */
    public int limitFor(int textureIndex, boolean colored, int width, int height) {
        int kind = colored ? 0 : 1;
        return textureIndex == kind ? sizeFor(kind, Math.max(width, height)) : UNLIMITED;
    }

    private int sizeFor(int kind, int side) {
        for (int size : SIZES)
            if (Math.max(longest[kind], side) <= size / 2 && area[kind] <= size * size / 4) return size;
        return UNLIMITED;
    }
}
