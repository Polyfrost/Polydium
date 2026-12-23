package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class AnimateTickDeferTest {
    private val level = Any()
    private val ran = mutableListOf<Int>()

    @BeforeEach
    fun drop() = AnimateTickDefer.flush(null)

    /** Runs a frame with the given ticks and returns what ran in it. */
    private fun frame(vararg ticks: Int, level: Any? = this.level, paused: Boolean = false, on: Boolean = true): List<Int> {
        ran.clear()
        AnimateTickDefer.frameStart(level, paused)
        for (tick in ticks) {
            if (on) {
                AnimateTickDefer.hold(level) { ran += tick }
            } else {
                AnimateTickDefer.flush(level)
                ran += tick
            }
        }
        return ran.toList()
    }

    @Test
    fun `runs once, two frames after the tick`() {
        assertEquals(listOf(listOf(), listOf(), listOf(1), listOf()), listOf(frame(1), frame(), frame(), frame()))
    }

    @Test
    fun `a tick that comes sooner runs the held call first`() {
        assertEquals(listOf(1), frame(1, 2))
        assertEquals(listOf(2), frame(3))
        assertEquals(listOf<Int>(), frame())
        assertEquals(listOf(3), frame(4))
        assertEquals(listOf<Int>(), frame())
        assertEquals(listOf(4), frame())
    }

    @Test
    fun `another level or none drops the held call`() {
        for (next in listOf(Any(), null)) {
            frame(1)
            assertEquals(listOf<Int>(), frame(level = next))
            assertFalse(AnimateTickDefer.pending())
        }
        frame(1)
        AnimateTickDefer.hold(Any()) { ran += 2 }
        assertEquals(listOf<Int>(), ran)
    }

    @Test
    fun `a pause holds the call until the game goes on`() {
        frame(1)
        repeat(5) { assertEquals(listOf<Int>(), frame(paused = true)) }
        assertEquals(listOf<Int>(), frame())
        assertEquals(listOf(1), frame())
    }

    @Test
    fun `switching neither loses nor repeats a tick`() {
        frame(1)
        assertEquals(listOf(1, 3), frame(3, on = false))
        assertEquals(listOf(4), frame(4, on = false))
        frame(5)
        assertEquals(listOf<Int>(), frame(on = false))
        assertEquals(listOf(5), frame(on = false))
        assertEquals(listOf<Int>(), frame())
    }
}
