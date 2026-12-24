package org.polyfrost.polydium.client.perf;

//? if < 26.2 {
/*import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;

*///?}
/**
 * State for MixinGlPassDepthClear: the cached framebuffer of the last render pass that had a depth texture attached at
 * level 0, the encoder that made the pass, and that texture object. A clear only uses it for the same encoder and the same
 * open texture object, so a new device, a closed texture or a new texture that got the old GL id never match. Render
 * thread only.
 */
public final class GlPassDepthClear {
    private static Object owner, texture;
    private static int passFbo;
    //? if < 26.2 {
    /*private static final Int2ObjectOpenHashMap<Object> ATTACHED = new Int2ObjectOpenHashMap<>();
    private static Object asked;
    *///?}

    private GlPassDepthClear() {
    }

    //? if < 26.2 {
    /*/^* Before 26.2 a color view finds its framebuffers by the depth texture's GL id alone, so a new depth texture that got a
     * closed one's id is handed a framebuffer that still holds the closed one. So the texture object each framebuffer was
     * made with is kept: this names it before the view is asked, null after. ^/
    public static void asks(Object texture) {
        asked = texture;
    }

    /^* The view made a framebuffer, with the depth texture it was asked for attached. ^/
    public static void created(int fbo) {
        if (asked != null) ATTACHED.put(fbo, asked);
        else ATTACHED.remove(fbo);
    }

    /^* Whether the framebuffer was made with this very texture object. False when nobody saw it being made. ^/
    public static boolean holds(int fbo, Object texture) {
        return texture != null && ATTACHED.get(fbo) == texture;
    }
    *///?}

    public static void pass(Object owner, int fbo, Object texture) {
        if (owner == null || fbo == 0 || texture == null) return; // keep the last one that had a depth texture
        GlPassDepthClear.owner = owner;
        GlPassDepthClear.texture = texture;
        passFbo = fbo;
    }

    /** A deleted framebuffer's id can come back for another one, so it is dropped with it. */
    public static void deleted(int fbo) {
        //? if < 26.2
        //ATTACHED.remove(fbo);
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
