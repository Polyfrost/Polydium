package org.polyfrost.polydium.client.perf;

/** Finds the smallest font texture that holds every glyph a font set can show, so none of its text spreads over more textures. */
public final class FontAtlasSize {
    public static final int UNLIMITED = Integer.MAX_VALUE;
    private static final int[] SIZES = {256, 512, 1024};
    // Vanilla's packer leaves gaps between glyphs of different sizes
    private static final double USABLE = 0.9;

    public static int limit = UNLIMITED;

    private final double[] colored = new double[SIZES.length];
    private final double[] greyscale = new double[SIZES.length];

    public interface Holder {
        void polydium$setAtlasSize(FontAtlasSize size);
    }

    public FontAtlasSize() {
        // Vanilla puts its missing and white glyphs in every font set
        add(5, 8, true);
        add(5, 8, true);
    }

    public void add(int width, int height, boolean colored) {
        double[] used = colored ? this.colored : this.greyscale;
        for (int i = 0; i < SIZES.length; i++)
            used[i] += share(SIZES[i], width) * share(SIZES[i], height);
    }

    // Glyphs are packed whole with a 1 px gap, so a texture only fits so many of them side by side
    private static double share(int size, int length) {
        return length > size ? Double.POSITIVE_INFINITY : 1.0 / ((size + 1) / (length + 1));
    }

    public boolean tooBig() {
        return colored[SIZES.length - 1] > USABLE;
    }

    /** Vanilla always opens a coloured texture first, so greyscale glyphs start in the second one. Any other texture means the estimate was too low. */
    public int limitFor(int textureIndex, boolean colored) {
        if (textureIndex != (colored ? 0 : 1) || tooBig()) return UNLIMITED;
        double[] used = colored ? this.colored : this.greyscale;
        for (int i = 0; i < SIZES.length; i++)
            if (used[i] <= USABLE) return SIZES[i];
        return UNLIMITED;
    }
}
