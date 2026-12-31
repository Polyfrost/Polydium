package org.polyfrost.polydium.test

//? if >= 26.3 {
import com.mojang.renderpearl.api.commands.RenderPass.RenderArea
import org.joml.Vector2i
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.IrisMixedSizes

class IrisMixedSizesTest {
    private val probe = IrisMixedSizes.PROBE

    private fun sizes(vararg buffers: Int) =
        IrisMixedSizes.sizes(buffers) { buffer ->
            when (buffer) {
                7 -> Vector2i(256, 256)
                8 -> Vector2i((probe * 0.75f).toInt(), (probe * 0.75f).toInt())
                else -> Vector2i(probe, probe)
            }
        }

    @Test
    fun `screen sized programs and programs without targets share a group`() {
        assertEquals(IrisMixedSizes.SCREEN, sizes(0, 2, 3, 5))
        assertEquals(IrisMixedSizes.SCREEN, sizes(1))
        assertEquals(IrisMixedSizes.SCREEN, sizes())
    }

    @Test
    fun `scaled, fixed and mixed targets get their own groups`() {
        val groups = listOf(sizes(0), sizes(8), sizes(7), sizes(0, 8))
        assertEquals(groups.size, groups.toSet().size)
        assertEquals(sizes(0, 8), sizes(8, 2, 3))
        assertNotEquals(sizes(8), sizes(8, 7))
    }

    @Test
    fun `scales that differ by one float step do not look the same`() {
        assertNotEquals((probe * 0.33333333f).toInt(), (probe * 0.3333333f).toInt())
    }

    @Test
    fun `the area is what every attachment covers`() {
        val area = RenderArea(0, 0, 1920, 1080)
        assertSame(area, IrisMixedSizes.clip(area, listOf(Vector2i(1920, 1080), Vector2i(1920, 1080))))
        assertEquals(RenderArea(0, 0, 1440, 810), IrisMixedSizes.clip(area, listOf(Vector2i(1920, 1080), Vector2i(1440, 810))))
        assertEquals(RenderArea(0, 0, 256, 810), IrisMixedSizes.clip(area, listOf(Vector2i(256, 1080), Vector2i(1440, 810))))
    }
}
//?}
