package org.polyfrost.polydium.client.perf

object TextureTickDefer {
    private var pending = false

    @JvmStatic fun atTick(): Boolean {
        val was = pending
        pending = true
        return was
    }

    @JvmStatic fun takePending(): Boolean {
        val was = pending
        pending = false
        return was
    }
}
