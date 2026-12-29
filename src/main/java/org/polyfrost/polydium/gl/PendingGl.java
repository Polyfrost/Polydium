package org.polyfrost.polydium.gl;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.joml.Vector4fc;
import org.jspecify.annotations.Nullable;

/**
 * Lets the backend ask whether raw OpenGL calls left something open without loading the translation layer.
 */
public final class PendingGl {
    /**
     * Whether the translation layer has the command buffer, possibly with an open render pass or missing a barrier.
     */
    public static boolean any;

    /**
     * Whether a mod has used the translation layer in this session.
     */
    static boolean loaded;

    private PendingGl() {
    }

    /**
     * Ends the layer's render pass and makes its writes visible. Call before recording anything else.
     */
    public static void flush() {
        Passes.flush();
        // ending the pass takes the command buffer once more
        any = false;
    }

    private static @Nullable Vector4fc clearColor;
    private static double clearDepth = Double.NaN;

    /**
     * Leaves the state behind that a clear of Minecraft's OpenGL backend would. {@code color} is null and {@code depth} NaN
     * when they aren't cleared.
     */
    public static void cleared(@Nullable Vector4fc color, double depth) {
        if (color != null) clearColor = color;
        if (!Double.isNaN(depth)) clearDepth = depth;
        if (loaded) GlRaster.cleared(color, depth);
    }

    /**
     * Whether a render pass that starts now is a detail of the backend, which raw OpenGL shouldn't see.
     */
    public static boolean hidden;
    private static @Nullable GpuTextureView passColor, passDepth;
    private static int passWidth, passHeight;

    /**
     * Sets the state that a render pass of Minecraft's OpenGL backend starts with, as mods use raw OpenGL inside of passes.
     */
    public static void beginPass(@Nullable GpuTextureView color, @Nullable GpuTextureView depth, int width, int height) {
        if (hidden) return;
        passColor = color;
        passDepth = depth;
        passWidth = width;
        passHeight = height;
        if (loaded) enterPass();
    }

    /**
     * Catches up with what happened before the translation layer was loaded.
     */
    static void load() {
        loaded = true;
        GlRaster.clearValues(clearColor, clearDepth);
        if (passWidth == 0) GlRaster.glViewport(0, 0, Host.windowWidth(), Host.windowHeight());
        else GlRaster.glViewport(0, 0, passWidth, passHeight);
        enterPass();
    }

    private static void enterPass() {
        if (passColor != null) GlRaster.beginPass(passColor, passDepth == null ? null : passDepth.texture(), passWidth, passHeight);
    }

    /**
     * Leaves the state behind that a render pass of Minecraft's OpenGL backend would.
     */
    public static void afterPass(int width, int height) {
        passColor = passDepth = null;
        if (loaded) GlRaster.afterPass(width, height);
    }
}
