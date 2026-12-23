package org.polyfrost.polydium.client.perf;

/**
 * State for MixinGlPassDepthClear: the cached framebuffer of the last render pass that had a depth texture attached at
 * level 0, the encoder that made the pass, and that texture object. A clear only uses it for the same encoder and the same
 * open texture object, so a new device, a closed texture or a new texture that got the old GL id never match. Render
 * thread only.
 */
public final class GlPassDepthClear {
    private static Object owner, texture;
    private static int passFbo;

    private GlPassDepthClear() {
    }

    public static void pass(Object owner, int fbo, Object texture) {
        if (owner == null || fbo == 0 || texture == null) return; // keep the last one that had a depth texture
        GlPassDepthClear.owner = owner;
        GlPassDepthClear.texture = texture;
        passFbo = fbo;
    }

    /** A deleted framebuffer's id can come back for another one, so it is dropped with it. */
    public static void deleted(int fbo) {
        if (fbo == passFbo) forget();
    }

    /** The encoder is closing with its device. */
    public static void closed(Object owner) {
        if (owner == GlPassDepthClear.owner) forget();
    }

    /** The framebuffer to clear this single-level depth texture in, or 0 for vanilla's way. */
    public static int framebufferFor(Object owner, Object texture, boolean textureClosed, int mipLevels, int layers) {
        return passFbo != 0 && owner == GlPassDepthClear.owner && texture == GlPassDepthClear.texture && !textureClosed
                && mipLevels == 1 && layers == 1 ? passFbo : 0;
    }

    private static void forget() {
        owner = texture = null;
        passFbo = 0;
    }
}
