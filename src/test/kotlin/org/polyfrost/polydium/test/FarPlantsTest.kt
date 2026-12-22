package org.polyfrost.polydium.test

import net.caffeinemc.mods.sodium.client.render.chunk.data.SectionRenderDataUnsafe
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.lwjgl.system.MemoryUtil
import org.polyfrost.polydium.client.perf.FarPlants
import org.polyfrost.polydium.client.perf.PlantBorder
import org.polyfrost.polydium.client.perf.PlantQuads
import java.util.Random

class FarPlantsTest {
    @Test
    fun `moves plants to the front and keeps both orders`() {
        val random = Random(1)
        repeat(500) {
            val quads = 1 + random.nextInt(40)
            val plants = PlantQuads()
            val isPlant = BooleanArray(quads) { random.nextBoolean() }
            for (quad in 0 until quads)
                if (isPlant[quad]) plants.add(quad * 4, quad * 4 + 4)
            val address = MemoryUtil.nmemAlloc(quads * 4L * 4L)
            for (vertex in 0 until quads * 4) MemoryUtil.memPutInt(address + vertex * 4L, vertex)

            plants.moveToFront(address, quads * 4, 4)

            val (front, back) = (0 until quads * 4).partition { isPlant[it / 4] }
            assertEquals(front.size, plants.vertices())
            assertEquals(front + back, (0 until quads * 4).map { MemoryUtil.memGetInt(address + it * 4L) })
            MemoryUtil.nmemFree(address)
        }
    }

    @Test
    fun `a range added twice counts once`() {
        val plants = PlantQuads()
        plants.add(4, 8)
        plants.add(8, 16)
        plants.add(8, 16)
        plants.add(20, 20)
        assertEquals(12, plants.vertices())
    }

    @Test
    fun `turning the option off and on again redraws what it hid`() {
        val border = PlantBorder()
        assertFalse(border.forget())

        border.move(-12, 0, 0)
        assertTrue(border.forget())
        assertFalse(border.forget())
        assertTrue(border.move(-12, 0, 0))

        border.move(0, 0, 0)
        assertFalse(border.forget())
    }

    @Test
    fun `border sorts sections by distance and waits for the camera to move`() {
        val border = PlantBorder()
        assertFalse(border.isFar(0, 0, 0))

        assertTrue(border.move(-12, 0, 0))
        assertFalse(border.isFar(4, 0, 0))
        assertTrue(border.isFar(5, 0, 0))
        assertFalse(border.move(-13, 1, -1))
        assertFalse(border.isFar(4, 0, 0))
        assertTrue(border.move(-14, 0, 0))
        assertTrue(border.isFar(3, 0, 0))

        assertTrue(border.move(-40, 0, 0))
        assertTrue(border.isFar(0, 0, 0))
        assertFalse(border.move(-50, 0, 0))

        assertTrue(border.move(4, 0, 4))
        assertFalse(border.isFar(7, 3, 7))
    }

    @Test
    fun `draw data without plants starts after them`() {
        val mesh = SectionRenderDataUnsafe.allocateHeap(1)
        SectionRenderDataUnsafe.setBaseVertex(mesh, 100)
        SectionRenderDataUnsafe.setSliceMask(mesh, 0b1000001)
        SectionRenderDataUnsafe.setVertexCount(mesh, 0, 12)
        SectionRenderDataUnsafe.setVertexCount(mesh, 1, 8)

        val some = FarPlants.withoutPlants(mesh, 8)
        assertEquals(108L, SectionRenderDataUnsafe.getBaseVertex(some))
        assertEquals(4L, SectionRenderDataUnsafe.getVertexCount(some, 0))
        assertEquals(8L, SectionRenderDataUnsafe.getVertexCount(some, 1))
        assertEquals(0b1000001, SectionRenderDataUnsafe.getSliceMask(some))

        val all = FarPlants.withoutPlants(mesh, 12)
        assertEquals(112L, SectionRenderDataUnsafe.getBaseVertex(all))
        assertEquals(0b0000001, SectionRenderDataUnsafe.getSliceMask(all))
        assertEquals(100L, SectionRenderDataUnsafe.getBaseVertex(mesh))
    }
}
