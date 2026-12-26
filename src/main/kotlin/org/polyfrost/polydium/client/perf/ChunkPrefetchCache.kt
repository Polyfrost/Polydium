package org.polyfrost.polydium.client.perf

interface ChunkPrefetchCache {
    fun `polydium$storedPrefetch`(): Array<Any>? {
        throw UnsupportedOperationException()
    }

    fun `polydium$prefetchGeneration`(): Int {
        throw UnsupportedOperationException()
    }

    fun `polydium$setPrefetch`(cullables: Array<Any>?, generation: Int) {
        throw UnsupportedOperationException()
    }

    fun `polydium$prefetch`(generation: Int): Array<Any>? = if (generation == this.`polydium$prefetchGeneration`()) this.`polydium$storedPrefetch`() else null

    fun `polydium$invalidatePrefetch`() {
        this.`polydium$setPrefetch`(null, 0)
    }
}
