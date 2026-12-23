package org.polyfrost.polydium.client.perf;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * What MixinGlPresentCachedFbo decides for one encoder, without GL calls so it can be tested. The present's own framebuffer
 * is used only after the blit hook has been seen, and only when this present's attachment hook ran too; it is attached
 * again when the texture object, its GL id or the level changes, and deleted when caching is switched off or released.
 * Render thread only.
 */
public final class GlPresentCache {
    public static final int ATTACHED = -1;
    private int fbo;
    private Object texture;
    private int color, level;
    private boolean cached, blitHooked;

    /** At the start of every present: nothing is cached for it until its attachment hook says so. */
    public void begin() {
        this.cached = false;
    }

    /**
     * At the present's attachment. Returns the framebuffer to attach the texture to: vanilla's when not caching, the own
     * one when its attachment is out of date, or {@link #ATTACHED} when the own one already holds it (nothing to attach).
     */
    public int attach(boolean enabled, int vanillaFbo, Object texture, int color, int level, IntSupplier create, IntConsumer delete) {
        this.cached = this.blitHooked && enabled;
        if (!this.cached) {
            this.release(delete);
            return vanillaFbo;
        }
        if (this.fbo == 0) {
            this.fbo = create.getAsInt();
            this.texture = null;
        }
        if (texture != this.texture || color != this.color || level != this.level) {
            this.texture = texture;
            this.color = color;
            this.level = level;
            return this.fbo;
        }
        return ATTACHED;
    }

    /** At the present's blit: the framebuffer to read from. */
    public int blitSource(int source) {
        this.blitHooked = true;
        return this.cached ? this.fbo : source;
    }

    /** Deletes the own framebuffer, if any, and forgets what it held. */
    public void release(IntConsumer delete) {
        if (this.fbo != 0) {
            delete.accept(this.fbo);
            this.fbo = 0;
        }
        this.texture = null;
        this.cached = false;
    }
}
