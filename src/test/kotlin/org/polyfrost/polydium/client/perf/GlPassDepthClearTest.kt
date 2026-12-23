package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GlPassDepthClearTest {
    private val encoder = Any()
    private val depth = Any()

    @Test
    fun `clears in the last pass framebuffer that had the depth texture`() {
        GlPassDepthClear.closed(encoder)
        GlPassDepthClear.pass(encoder, 7, depth)
        GlPassDepthClear.pass(encoder, 9, null) // a pass without depth keeps the last one
        assertEquals(7, GlPassDepthClear.framebufferFor(encoder, depth, false, 1, 1))
        assertEquals(0, GlPassDepthClear.framebufferFor(encoder, Any(), false, 1, 1)) // another texture, even with the old GL id
        assertEquals(0, GlPassDepthClear.framebufferFor(encoder, depth, false, 2, 1)) // mipmapped
        assertEquals(0, GlPassDepthClear.framebufferFor(encoder, depth, false, 1, 6)) // layered
        assertEquals(0, GlPassDepthClear.framebufferFor(encoder, depth, true, 1, 1)) // closed
        GlPassDepthClear.deleted(8)
        assertEquals(7, GlPassDepthClear.framebufferFor(encoder, depth, false, 1, 1))
        GlPassDepthClear.deleted(7) // its id may be reused for another framebuffer
        assertEquals(0, GlPassDepthClear.framebufferFor(encoder, depth, false, 1, 1))
    }

    @Test
    fun `belongs to the encoder that made the pass`() {
        val other = Any()
        GlPassDepthClear.pass(encoder, 7, depth)
        assertEquals(0, GlPassDepthClear.framebufferFor(other, depth, false, 1, 1)) // a new device's encoder
        GlPassDepthClear.closed(other)
        assertEquals(7, GlPassDepthClear.framebufferFor(encoder, depth, false, 1, 1))
        GlPassDepthClear.closed(encoder)
        assertEquals(0, GlPassDepthClear.framebufferFor(encoder, depth, false, 1, 1))
    }
}
