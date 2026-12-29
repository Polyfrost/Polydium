package org.polyfrost.polydium.gl;

import org.lwjgl.vulkan.VK12;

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
     * Readies a texture for Minecraft's pipelines to draw to. They are made for RGBA, but uploads of BGRA pixels get a BGRA image.
     */
    public static void renderTarget(int name) {
        GlTexture texture = GlTextures.get(name);
        if (texture != null && texture.vkFormat == VK12.VK_FORMAT_B8G8R8A8_UNORM) GlTextures.reallocate(texture, texture.levels, VK12.VK_FORMAT_R8G8B8A8_UNORM);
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
