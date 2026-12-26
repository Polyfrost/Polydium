package org.polyfrost.polydium.client.perf

import java.util.function.IntConsumer
import java.util.function.IntSupplier

/**
 * What MixinGlPresentCachedFbo decides for one encoder, without GL calls so it can be tested. The present's own framebuffer
 * is used only after the blit hook has been seen, and only when this present's attachment hook ran too; it is attached
 * again when the texture object, its GL id or the level changes, and deleted when released.
 * Render thread only.
 */
class GlPresentCache {
    private var fbo = 0
    private var texture: Any? = null
    private var color = 0
    private var level = 0
    private var cached = false
    private var blitHooked = false

    /**
     * At the start of every present: nothing is cached for it until its attachment hook says so.
     */
    fun begin() {
        this.cached = false
    }

    /**
     * At the present's attachment. Returns the framebuffer to attach the texture to: vanilla's when not caching, the own
     * one when its attachment is out of date, or [ATTACHED] when the own one already holds it (nothing to attach).
     */
    fun attach(enabled: Boolean, vanillaFbo: Int, texture: Any, color: Int, level: Int, create: IntSupplier): Int {
        this.cached = this.blitHooked && enabled
        if (!this.cached)
            return vanillaFbo
        if (this.fbo == 0) {
            this.fbo = create.asInt
            this.texture = null
        }
        if (texture !== this.texture || color != this.color || level != this.level) {
            this.texture = texture
            this.color = color
            this.level = level
            return this.fbo
        }
        return ATTACHED
    }

    /**
     * At the present's blit: the framebuffer to read from.
     */
    fun blitSource(source: Int): Int {
        this.blitHooked = true
        return if (this.cached) this.fbo else source
    }

    /**
     * Deletes the own framebuffer, if any, and forgets what it held.
     */
    fun release(delete: IntConsumer) {
        if (this.fbo != 0) {
            delete.accept(this.fbo)
            this.fbo = 0
        }
        this.texture = null
        this.cached = false
    }

    companion object {
        const val ATTACHED = -1
    }
}
