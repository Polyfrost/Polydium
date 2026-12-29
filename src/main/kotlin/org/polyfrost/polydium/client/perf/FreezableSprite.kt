package org.polyfrost.polydium.client.perf

// On SpriteContents.AnimationState
interface FreezableSprite {
    fun `polydium$freeze`() {
        throw UnsupportedOperationException()
    }
}
