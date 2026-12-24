package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.FontAtlasSize
import org.polyfrost.polydium.client.perf.FontAtlasSize.UNLIMITED

class FontAtlasSizeTest {
    private fun sizeOf(count: Int, width: Int, height: Int) =
        FontAtlasSize().apply { repeat(count) { add(width, height, true) } }.limitFor(0, true)

    @Test
    fun `picks the smallest texture that holds the whole set`() {
        assertEquals(256, sizeOf(0, 8, 8))
        assertEquals(256, sizeOf(256, 8, 8))
        assertEquals(512, sizeOf(1000, 8, 8))
        assertEquals(1024, sizeOf(256, 32, 32))
        assertEquals(UNLIMITED, sizeOf(20000, 16, 16))
    }

    @Test
    fun `counts whole glyphs and not only their area`() {
        assertEquals(256, sizeOf(1, 120, 120))
        assertEquals(512, sizeOf(1, 255, 255))
        assertEquals(512, sizeOf(1, 257, 8))
        assertEquals(512, sizeOf(2, 129, 129))
        assertEquals(UNLIMITED, sizeOf(1, 1025, 8))
    }

    @Test
    fun `only the first texture of each kind is limited`() {
        val atlas = FontAtlasSize()
        assertEquals(256, atlas.limitFor(0, true))
        assertEquals(256, atlas.limitFor(1, false))
        assertEquals(UNLIMITED, atlas.limitFor(1, true))
        assertEquals(UNLIMITED, atlas.limitFor(2, false))
    }

    @Test
    fun `greyscale glyphs do not grow the coloured texture`() {
        val atlas = FontAtlasSize().apply { repeat(20000) { add(16, 16, false) } }
        assertEquals(256, atlas.limitFor(0, true))
        assertEquals(UNLIMITED, atlas.limitFor(1, false))
    }

    @Test
    fun `an unfinished scan limits nothing`() {
        val atlas = FontAtlasSize().apply { repeat(20000) { add(16, 16, true) } }
        assertEquals(UNLIMITED, atlas.limitFor(1, false))
    }
}
