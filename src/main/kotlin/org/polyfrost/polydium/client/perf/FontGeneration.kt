package org.polyfrost.polydium.client.perf

object FontGeneration {
    @Volatile private var generation = 0

    @JvmStatic fun get(): Int = generation

    @JvmStatic fun bump() {
        generation++
    }
}
