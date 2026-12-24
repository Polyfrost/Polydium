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

    //? if < 26.2 {
    /*/^* A color view as the game has it: it finds its framebuffers by the depth texture's GL id alone. ^/
    private class View(private var next: Int) {
        private val fbos = HashMap<Int, Int>()

        fun getFbo(id: Int): Int = fbos.getOrPut(id) { next++.also { GlPassDepthClear.created(it) } }
    }

    private fun pass(view: View, texture: Any, id: Int): Int {
        GlPassDepthClear.asks(texture)
        val fbo = view.getFbo(id)
        GlPassDepthClear.asks(null)
        if (GlPassDepthClear.holds(fbo, texture)) GlPassDepthClear.pass(encoder, fbo, texture)
        return fbo
    }

    @Test
    fun `a new depth texture with a closed one's id is not cleared in the closed one's framebuffer`() {
        val view = View(20)
        val a = Any()
        val b = Any()
        assertEquals(20, pass(view, a, 5))
        assertEquals(20, GlPassDepthClear.framebufferFor(encoder, a, false, 1, 1))
        assertEquals(0, GlPassDepthClear.framebufferFor(encoder, a, true, 1, 1)) // A is closed
        assertEquals(20, pass(view, b, 5)) // B got A's id, so the view returns A's framebuffer
        assertEquals(0, GlPassDepthClear.framebufferFor(encoder, b, false, 1, 1))
        assertEquals(21, pass(view, b, 6)) // one made for B is fine
        assertEquals(21, GlPassDepthClear.framebufferFor(encoder, b, false, 1, 1))
        GlPassDepthClear.deleted(20)
        GlPassDepthClear.deleted(21)
        assertEquals(false, GlPassDepthClear.holds(21, b))
    }

    @Test
    fun `a framebuffer nobody saw being made is not used`() {
        val view = View(30)
        view.getFbo(5) // made outside a pass
        assertEquals(30, pass(view, depth, 5))
        assertEquals(false, GlPassDepthClear.holds(30, depth))
    }
    *///?}
}
