package org.polyfrost.polydium.test

//? if >= 1.21.11 {
import it.unimi.dsi.fastutil.objects.ReferenceArrayList
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.VulkanDynamicState

class VulkanDynamicStateTest {
    private fun changes(vararg values: Any?, buffer: Long = 1L, layout: Long = 2L) =
        VulkanDynamicState.changesDescriptors(buffer, layout, ReferenceArrayList<Any?>(values))

    private fun taken() = VulkanDynamicState.takeChangedDescriptors()

    @BeforeEach
    fun reset() = VulkanDynamicState.reset()

    @Test
    fun `marks every changed binding and nothing else`() {
        assertTrue(changes("a", "b", "c", "d"))
        assertEquals(-1L, taken())

        assertTrue(changes("a", "x", "c", "y"))
        assertEquals(0b1010L, taken())
        assertFalse(changes("a", "x", "c", "y"))
    }

    @Test
    fun `a push that was not compared first writes everything`() {
        changes("a", "b")
        changes("a", "c")
        assertEquals(0b10L, taken())
        assertEquals(-1L, taken())
    }

    @Test
    fun `another layout, buffer or a reset writes everything`() {
        changes("a", "b")
        assertTrue(changes("a", "b", layout = 3L))
        assertEquals(-1L, taken())
        assertTrue(changes("a", "b", buffer = 4L, layout = 3L))
        assertEquals(-1L, taken())
        VulkanDynamicState.reset()
        assertTrue(changes("a", "b", buffer = 4L, layout = 3L))
        assertEquals(-1L, taken())
    }

    @Test
    fun `a missing value writes everything, also next time`() {
        changes("a", "b", "c")
        assertTrue(changes("x", null, "c"))
        assertEquals(-1L, taken())
        assertTrue(changes("x", "b", "c"))
        assertEquals(-1L, taken())
    }

    @Test
    fun `more bindings than mask bits write everything`() {
        val values = Array<Any?>(65) { "v$it" }
        changes(*values)
        values[64] = "changed"
        assertTrue(changes(*values))
        assertEquals(-1L, taken())
    }

    @Test
    fun `buffer bindings last for one command buffer`() {
        fun index(buffer: Long) = VulkanDynamicState.bindings(buffer).changesIndexBuffer(7L, 0L, 1)
        fun vertex(buffer: Long) = VulkanDynamicState.bindings(buffer).changesVertexBuffer(0, 8L, 64L)

        assertTrue(index(1L))
        assertTrue(vertex(1L))
        assertFalse(index(1L))
        assertFalse(vertex(1L))

        assertTrue(index(2L))
        assertTrue(vertex(2L))
        assertTrue(index(1L))

        VulkanDynamicState.reset()
        assertTrue(index(1L))
        assertTrue(vertex(1L))
    }
}
//?}
