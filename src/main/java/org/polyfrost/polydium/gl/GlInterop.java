package org.polyfrost.polydium.gl;

/**
 * Hands images of the translation layer to the backend.
 */
public final class GlInterop {
    /**
     * An image in the general layout, with its VkFormat.
     */
    public record Image(long image, int format) {
    }

    private GlInterop() {
    }

    /**
     * The image behind a texture name. The backend may use it from now on, so the layer stops assuming that it knows of
     * every use.
     */
    public static Image share(int name) {
        GlTexture texture = GlTextures.get(name);
        if (texture == null || texture.image == 0) texture = GlTextures.missing(GlState.T_2D);
        texture.shared = true;
        return new Image(texture.image, texture.vkFormat);
    }

    /**
     * Drops what was made for a buffer of the backend's that goes away.
     */
    public static void forgetBuffer(int name) {
        GlBuffers.forget(name);
    }

    public static boolean isCurrent(int name, long image) {
        GlTexture texture = GlTextures.get(name);
        return texture != null && texture.image == image;
    }
}
