package org.polyfrost.polydium.client.perf

//? if < 26.2 {
/*import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap

*///?}
/**
 * State for MixinGlPassDepthClear: the cached framebuffer of the last render pass that had a depth texture attached at
 * level 0, the encoder that made the pass, and that texture object. A clear only uses it for the same encoder and the same
 * open texture object, so a new device, a closed texture or a new texture that got the old GL id never match. Render
 * thread only.
 */
object GlPassDepthClear {
    private var owner: Any? = null
    private var texture: Any? = null
    private var passFbo = 0

    //? if < 26.2 {
    /*private val ATTACHED = Int2ObjectOpenHashMap<Any>()
    private var asked: Any? = null

    // Before 26.2 a color view finds its framebuffers by the depth texture's GL id alone, so a new depth texture that got a
    // closed one's id is handed a framebuffer that still holds the closed one. So the texture object each framebuffer was
    // made with is kept: this names it before the view is asked, null after.
    @JvmStatic fun asks(texture: Any?) {
        asked = texture
    }

    // The view made a framebuffer, with the depth texture it was asked for attached.
    @JvmStatic fun created(fbo: Int) {
        val asked = asked
        if (asked != null) ATTACHED.put(fbo, asked)
        else ATTACHED.remove(fbo)
    }

    // Whether the framebuffer was made with this very texture object. False when nobody saw it being made.
    @JvmStatic fun holds(fbo: Int, texture: Any?): Boolean = texture != null && ATTACHED.get(fbo) === texture
    *///?}

    @JvmStatic fun pass(owner: Any?, fbo: Int, texture: Any?) {
        if (owner == null || fbo == 0 || texture == null) return // keep the last one that had a depth texture
        this.owner = owner
        this.texture = texture
        passFbo = fbo
    }

    /**
     * A deleted framebuffer's id can come back for another one, so it is dropped with it.
     */
    @JvmStatic fun deleted(fbo: Int) {
        //? if < 26.2
        //ATTACHED.remove(fbo)
        if (fbo == passFbo) forget()
    }

    /**
     * The encoder is closing with its device.
     */
    @JvmStatic fun closed(owner: Any) {
        if (owner === this.owner) forget()
    }

    /**
     * The framebuffer to clear this single-level depth texture in, or 0 for vanilla's way.
     */
    @JvmStatic fun framebufferFor(owner: Any, texture: Any, textureClosed: Boolean, mipLevels: Int, layers: Int): Int {
        val matches = passFbo != 0 && owner === this.owner && texture === this.texture && !textureClosed && mipLevels == 1 && layers == 1
        return if (matches) passFbo else 0
    }

    private fun forget() {
        owner = null
        texture = null
        passFbo = 0
    }
}
