package org.polyfrost.polydium.client.perf

interface UpscaledSprite {
    fun `polydium$upscale`(): Int {
        throw UnsupportedOperationException()
    }

    fun `polydium$setUpscale`(factor: Int) {
        throw UnsupportedOperationException()
    }
}
