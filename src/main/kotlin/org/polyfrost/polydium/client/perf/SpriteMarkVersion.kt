package org.polyfrost.polydium.client.perf

object SpriteMarkVersion {
    private var version = 0L

    @JvmStatic fun current(): Long = version

    @JvmStatic fun bump() {
        version++
    }
}
