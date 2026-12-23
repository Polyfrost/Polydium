package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GlPresentCacheTest {
    private val drawFbo = 3
    private var made = 0
    private val deleted = mutableListOf<Int>()
    private val create = { ++made + 100 }
    private val delete = { fbo: Int -> deleted += fbo; Unit }
    private val frame = Any()

    /** One present: begin, then the hooks that ran. Returns (attach target or null, blit source or null). */
    private fun GlPresentCache.present(texture: Any = frame, enabled: Boolean = true, color: Int = 9, level: Int = 0,
                                       attachHook: Boolean = true, blitHook: Boolean = true): Pair<Int?, Int?> {
        begin()
        val target = if (attachHook) attach(enabled, drawFbo, texture, color, level, create, delete) else null
        val source = if (blitHook) blitSource(drawFbo) else null
        return target to source
    }

    @Test
    fun `stays vanilla until the blit hook has been seen, then attaches once`() {
        val cache = GlPresentCache()
        assertEquals(drawFbo to drawFbo, cache.present()) // first present: blit hook not seen yet
        assertEquals(101 to 101, cache.present())
        assertEquals(GlPresentCache.ATTACHED to 101, cache.present()) // same texture: no attachment
        assertEquals(1, made)
    }

    @Test
    fun `a missing blit hook keeps every present vanilla`() {
        val cache = GlPresentCache()
        repeat(3) { assertEquals(drawFbo to null, cache.present(blitHook = false)) }
        assertEquals(0, made)
    }

    @Test
    fun `a present whose attachment hook did not run blits from vanilla's framebuffer`() {
        val cache = GlPresentCache()
        cache.present(); cache.present() // cached now
        assertEquals(null to drawFbo, cache.present(attachHook = false))
        assertEquals(GlPresentCache.ATTACHED to 101, cache.present())
    }

    @Test
    fun `attaches again when the texture object, its id or the level changes`() {
        val cache = GlPresentCache()
        cache.present(); cache.present()
        assertEquals(101 to 101, cache.present(texture = Any()))
        assertEquals(101 to 101, cache.present(texture = frame))
        assertEquals(101 to 101, cache.present(color = 10))
        assertEquals(101 to 101, cache.present(color = 10, level = 1))
        assertEquals(GlPresentCache.ATTACHED to 101, cache.present(color = 10, level = 1))
    }

    @Test
    fun `switching off deletes the framebuffer, switching on makes a new one`() {
        val cache = GlPresentCache()
        cache.present(); cache.present()
        assertEquals(drawFbo to drawFbo, cache.present(enabled = false))
        assertEquals(listOf(101), deleted)
        assertEquals(drawFbo to drawFbo, cache.present(enabled = false))
        assertEquals(listOf(101), deleted)
        assertEquals(102 to 102, cache.present())
    }

    @Test
    fun `release deletes the framebuffer once`() {
        val cache = GlPresentCache()
        cache.present(); cache.present()
        cache.release(delete)
        cache.release(delete)
        assertEquals(listOf(101), deleted)
        assertEquals(102 to 102, cache.present())
    }
}
