package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.lwjgl.system.MemoryUtil
import org.polyfrost.polydium.client.perf.SmallTerrainVertex
import kotlin.math.abs

class SmallTerrainVertexTest {
    private val step = 1f / 2048f

    @Test
    fun `every position decodes to itself`() {
        for (position in 0..0xFFFF) assertEquals(position, SmallTerrainVertex.position(SmallTerrainVertex.block(position)))
    }

    @Test
    fun `both ends of the range hold and nothing wraps`() {
        assertEquals(0, SmallTerrainVertex.position(-8f))
        assertEquals(-8f, SmallTerrainVertex.block(0))
        assertEquals(0xFFFF, SmallTerrainVertex.position(24f - step))
        assertEquals(24f - step, SmallTerrainVertex.block(0xFFFF))
        assertEquals(0xFFFF, SmallTerrainVertex.position(24f))
        assertEquals(0, SmallTerrainVertex.position(-9f))
        assertEquals(0xFFFF, SmallTerrainVertex.position(100f))
    }

    @Test
    fun `positions move by one step at most`() {
        var block = -8f
        while (block < 24f - step) {
            assertTrue(abs(SmallTerrainVertex.block(SmallTerrainVertex.position(block)) - block) <= step, "$block")
            block += 0.00037f
        }
    }

    @Test
    fun `both sides of a section border meet`() {
        for (pixel in -128 until 128) {
            val block = pixel / 16f
            assertEquals(block, SmallTerrainVertex.block(SmallTerrainVertex.position(block)))
            assertEquals(block + 16f, SmallTerrainVertex.block(SmallTerrainVertex.position(block + 16f)))
        }
    }

    @Test
    fun `thin layers stay apart`() {
        for (pixel in 0..256) for (offset in floatArrayOf(0.001f / 16f, 0.002f / 16f, 0.001f)) {
            val plane = SmallTerrainVertex.position(pixel / 16f)
            assertNotEquals(plane, SmallTerrainVertex.position(pixel / 16f + offset))
            assertNotEquals(plane, SmallTerrainVertex.position(pixel / 16f - offset))
        }
    }

    @Test
    fun `every field lands where the shader reads it`() {
        val address = MemoryUtil.nmemAlloc(16)
        val light = SmallTerrainVertex.light(0x00F00050)
        val u = SmallTerrainVertex.texture(0.5f, 0.25f)
        val v = SmallTerrainVertex.texture(0.5f, 0.75f)
        SmallTerrainVertex.write(address, 16f, -8f, 0.5f, 0xFF332211.toInt(), 255, u, v, light)

        fun short(offset: Int) = MemoryUtil.memGetShort(address + offset).toInt() and 0xFFFF
        fun byte(offset: Int) = MemoryUtil.memGetByte(address + offset).toInt() and 0xFF
        assertEquals(listOf(16f, -8f, 0.5f), listOf(0, 2, 4).map { SmallTerrainVertex.block(short(it)) })
        assertEquals(listOf(0x58, 0xF8), listOf(6, 7).map(::byte))
        assertEquals(listOf(0x11, 0x22, 0x33, 255), listOf(8, 9, 10, 11).map(::byte))
        assertEquals(8193, short(12))
        assertEquals(0x8000 or 24575, short(14))
        MemoryUtil.nmemFree(address)
    }

    @Test
    fun `shader patches`() {
        val include = "#include <sodium:chunk_vertex.glsl>"
        val patched = SmallTerrainVertex.withSmallDecode("a\n$include\nb")
        assertTrue(patched.startsWith("a\n#ifdef POLYDIUM_SMALL_VERTEX\n"))
        assertTrue(patched.endsWith("#else\n$include\n#endif\nb"))
        for (name in listOf(SmallTerrainVertex.POSITION_LIGHT, SmallTerrainVertex.COLOR_SECTION, SmallTerrainVertex.TEX_COORD))
            assertTrue(patched.contains(" in uvec") && patched.contains("$name;"))
        assertEquals(
            "gl_Position = u_ProjectionMatrix * (u_ModelViewMatrix * vec4(position, 1.0));",
            SmallTerrainVertex.groupTransform("gl_Position = u_ProjectionMatrix * u_ModelViewMatrix * vec4(position, 1.0);"),
        )
    }
}
