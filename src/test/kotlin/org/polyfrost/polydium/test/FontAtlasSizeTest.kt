package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.FontAtlasSize
import org.polyfrost.polydium.client.perf.FontAtlasSize.UNLIMITED

class FontAtlasSizeTest {
    private fun sizeOf(count: Int, width: Int, height: Int) =
        FontAtlasSize().apply { repeat(count) { add(width, height) } }.size()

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
        assertEquals(256, FontAtlasSize.limitFor(256, 0, true))
        assertEquals(256, FontAtlasSize.limitFor(256, 1, false))
        assertEquals(UNLIMITED, FontAtlasSize.limitFor(256, 1, true))
        assertEquals(UNLIMITED, FontAtlasSize.limitFor(256, 2, false))
    }
}
