package org.polyfrost.polydium.client.perf

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ViaFabricPlusGlyphsTest {
    @Test
    fun `answers like the map, also after it grows`() {
        val map = Int2ObjectOpenHashMap<String>()
        val probes = listOf(-1, 0, 65, 0x1F600, Character.MAX_CODE_POINT, Int.MAX_VALUE)
        fun check() = probes.forEach { assertEquals(map.containsKey(it), ViaFabricPlusGlyphs.contains(map, it)) }

        check()
        map.put(65, "a")
        map.put(-1, "negative")
        check()
        map.put(0x1F600, "emoji")
        check()
    }
}
