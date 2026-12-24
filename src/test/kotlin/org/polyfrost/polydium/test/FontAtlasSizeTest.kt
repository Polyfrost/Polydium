package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.FontAtlasSize

class FontAtlasSizeTest {
    @Test
    fun `starts at the vanilla size and doubles per texture`() {
        assertEquals(listOf(256, 512, 1024, 2048), (0..3).map { FontAtlasSize.limitFor(it, 5, 8) })
        assertTrue(FontAtlasSize.limitFor(500, 5, 8) >= 16384)
    }

    @Test
    fun `makes room for a glyph larger than the next size`() {
        assertEquals(256, FontAtlasSize.limitFor(0, 256, 256))
        assertEquals(512, FontAtlasSize.limitFor(0, 257, 8))
        assertEquals(1024, FontAtlasSize.limitFor(1, 8, 1000))
        assertEquals(1024, FontAtlasSize.limitFor(2, 300, 300))
    }
}
