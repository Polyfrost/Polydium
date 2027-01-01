package org.polyfrost.polydium.client.perf

import kotlin.math.max

/** Picks a small font texture for a font set when every glyph the set can show fits with room to spare, so its text does not spread over more textures. */
class FontAtlasSize {
    /** The last added glyph's kind no longer fits a small texture, so more glyphs of that kind change nothing. */
    @JvmField
    var full = false
    private val area = LongArray(2)
    private val longest = IntArray(2)

    init {
        // Vanilla puts its missing and white glyphs in every font set
        add(5, 8, true)
        add(5, 8, true)
    }

    fun add(width: Int, height: Int, colored: Boolean) {
        val kind = if (colored) 0 else 1
        area[kind] += (width + 1L) * (height + 1L)
        longest[kind] = max(longest[kind], max(width, height))
        full = sizeFor(kind, 0) == UNLIMITED
    }

    /** Vanilla always opens a coloured texture first, so greyscale glyphs start in the second one. Any other texture means the set did not fit after all. */
    fun limitFor(textureIndex: Int, colored: Boolean, width: Int, height: Int): Int {
        val kind = if (colored) 0 else 1
        return if (textureIndex == kind) sizeFor(kind, max(width, height)) else UNLIMITED
    }

    private fun sizeFor(kind: Int, side: Int): Int {
        for (size in SIZES) {
            if (max(longest[kind], side) <= size / 2 && area[kind] <= size * size / 4) return size
        }
        return UNLIMITED
    }

    interface Holder {
        fun `polydium$setAtlasSize`(size: FontAtlasSize) {
            throw UnsupportedOperationException()
        }
    }

    companion object {
        const val UNLIMITED = Int.MAX_VALUE
        private val SIZES = intArrayOf(256, 512)

        @JvmField
        var limit = UNLIMITED
    }
}
