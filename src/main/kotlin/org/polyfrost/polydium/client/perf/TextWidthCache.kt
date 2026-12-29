package org.polyfrost.polydium.client.perf

interface TextWidthCacheAccess {
    fun `polydium$enableWidthCache`() {
        throw UnsupportedOperationException()
    }
}

class TextWidthCache(private val limit: Int) {
    private val widths = HashMap<String, Int>()
    private var generation = 0

    fun get(text: String, generation: Int): Int? {
        if (generation != this.generation) {
            this.widths.clear()
            this.generation = generation
            return null
        }
        return if (text.length > MAX_LENGTH) null else this.widths[text]
    }

    fun put(text: String, generation: Int, width: Int) {
        if (generation != this.generation || text.length > MAX_LENGTH) {
            return
        }
        if (this.widths.size >= this.limit) {
            this.widths.clear()
        }
        this.widths.put(text, width)
    }

    companion object {
        @JvmField val LIMIT: Int = Integer.getInteger("polydium.textWidthCache", 4096)
        private const val MAX_LENGTH = 256
    }
}
