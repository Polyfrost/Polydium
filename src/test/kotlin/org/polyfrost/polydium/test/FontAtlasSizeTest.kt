package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.FontAtlasSize
import org.polyfrost.polydium.client.perf.FontAtlasSize.UNLIMITED

class FontAtlasSizeTest {
    private fun sizeOf(count: Int, width: Int, height: Int) =
        FontAtlasSize().apply { repeat(count) { add(width, height, true) } }.limitFor(0, true, width, height)

    @Test
    fun `picks the smallest texture that holds the whole set`() {
        assertEquals(256, sizeOf(0, 8, 8))
        assertEquals(256, sizeOf(200, 8, 8))
        assertEquals(512, sizeOf(256, 8, 8))
        assertEquals(UNLIMITED, sizeOf(256, 32, 32))
    }

    @Test
    fun `keeps long glyphs to half the texture`() {
        assertEquals(256, sizeOf(1, 120, 120))
        assertEquals(512, sizeOf(1, 251, 8))
        assertEquals(512, sizeOf(1, 8, 251))
        assertEquals(UNLIMITED, sizeOf(1, 257, 8))
    }

    @Test
    fun `the first texture holds the glyph that opens it`() {
        assertEquals(512, FontAtlasSize().limitFor(0, true, 8, 200))
        assertEquals(UNLIMITED, FontAtlasSize().limitFor(1, false, 300, 8))
    }

    @Test
    fun `only the first texture of each kind is limited`() {
        val atlas = FontAtlasSize()
        assertEquals(256, atlas.limitFor(0, true, 8, 8))
        assertEquals(256, atlas.limitFor(1, false, 8, 8))
        assertEquals(UNLIMITED, atlas.limitFor(1, true, 8, 8))
        assertEquals(UNLIMITED, atlas.limitFor(2, false, 8, 8))
    }

    @Test
    fun `greyscale and coloured glyphs count apart`() {
        val atlas = FontAtlasSize().apply { repeat(20000) { add(16, 16, false) } }
        assertEquals(256, atlas.limitFor(0, true, 8, 8))
        assertEquals(UNLIMITED, atlas.limitFor(1, false, 8, 8))
        assertFalse(atlas.tooBig())
        repeat(20000) { atlas.add(16, 16, true) }
        assertTrue(atlas.tooBig())
    }
}
