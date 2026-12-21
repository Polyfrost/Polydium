package org.polyfrost.polydium.test

//? if >= 26.3 && < 26.4 {
/*import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.IrisVulkanProtection

class IrisVulkanProtectionTest {

    @Test
    fun `a malformed crash count reads as no crash`() {
        assertEquals(2, IrisVulkanProtection.parseCount("2\n"))
        assertEquals(0, IrisVulkanProtection.parseCount(""))
        assertEquals(0, IrisVulkanProtection.parseCount("two"))
        assertEquals(0, IrisVulkanProtection.parseCount("-5"))
        assertEquals(0, IrisVulkanProtection.parseCount("99999999999"))
    }

    @Test
    fun `switching to OpenGL replaces or adds the backend and keeps the rest`() {
        val expected = listOf("version:1", "fov:0.5", "preferredGraphicsBackend:\"opengl\"")
        assertEquals(expected, IrisVulkanProtection.withOpenGl(listOf("version:1", "preferredGraphicsBackend:\"vulkan\"", "fov:0.5")))
        assertEquals(expected, IrisVulkanProtection.withOpenGl(listOf("version:1", "fov:0.5")))
    }
}
*///?}
