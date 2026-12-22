package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class XaeroConfigMemoTest {
    private val option = Any()
    private val memo = XaeroConfigMemo()

    private fun read(frame: Long = 1, tick: Long = 1, inLevel: Boolean = true, hasPlayer: Boolean = true) = memo.get(option, frame, tick, inLevel, hasPlayer)

    private fun remember() {
        read()
        memo.put(option, "a")
        assertEquals("a", read())
    }

    @Test
    fun `value lasts until the frame, tick, level, player or config changes`() {
        remember()
        assertNull(read(frame = 2))
        remember()
        assertNull(read(tick = 2))
        remember()
        assertNull(read(inLevel = false))
        remember()
        assertNull(read(hasPlayer = false))
        remember()
        XaeroConfigMemo.configChanged()
        assertNull(read())
    }

    @Test
    fun `value read before a config change is not kept`() {
        read()
        XaeroConfigMemo.configChanged()
        memo.put(option, "old")
        assertNull(read())
        assertNull(read())
    }
}
