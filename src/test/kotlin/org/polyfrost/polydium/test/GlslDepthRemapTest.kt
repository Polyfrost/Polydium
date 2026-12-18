package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.vulkan.glsl.GlslDepthRemap

class GlslDepthRemapTest {
    @Test
    fun `renames every main through the preprocessor`() {
        val source = """
            #version 150
            #ifdef FLAT
            void main() { gl_Position = vec4(0.0); }
            #else
            // void main() {}
            void main()
            {
                gl_Position = vec4(1.0);
            }
            #endif
        """.trimIndent()
        val out = GlslDepthRemap.glToVulkanDepth(source)

        assertTrue(out.startsWith("#version 150\n#define main polydium_glMain\n#ifdef FLAT\n"))
        assertTrue(out.contains("#endif\n#undef main\nvoid main() {\n  polydium_glMain();"))
        assertEquals(1, Regex("void main\\(\\) \\{\n  polydium_glMain").findAll(out).count())
    }

    @Test
    fun `leaves shaders without main alone`() {
        val source = "#version 150\nfloat f() { return 1.0; }\n"
        assertEquals(source, GlslDepthRemap.glToVulkanDepth(source))
    }
}
