package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NvidiaGlTest {
    @Test
    fun `only the NVIDIA OpenGL driver`() {
        assertTrue(NvidiaGl.matches("OpenGL", "NVIDIA Corporation"))
        assertFalse(NvidiaGl.matches("Vulkan", "NVIDIA"))
        assertFalse(NvidiaGl.matches("OpenGL", "ATI Technologies Inc."))
        assertFalse(NvidiaGl.matches("OpenGL", "AMD"))
        assertFalse(NvidiaGl.matches("OpenGL", "Intel"))
        assertFalse(NvidiaGl.matches("OpenGL", "Mesa"))
        assertFalse(NvidiaGl.matches("OpenGL", null))
    }
}
