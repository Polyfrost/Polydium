package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.vulkan.glsl.GlslDepthRemap
import org.polyfrost.polydium.vulkan.glsl.GlslRelaxer

class GlslDepthRemapTest {
    private fun remap(source: String) = GlslDepthRemap.glToVulkanDepth(GlslRelaxer.relax(source))

    private fun assertRemapped(out: String) {
        assertTrue(out.startsWith("#version 150\n"), out)
        assertTrue(out.endsWith("\nvoid main() {\n  polydium_glMain();\n  gl_Position.z = (gl_Position.z + gl_Position.w) * 0.5;\n}\n"), out)
        assertEquals(1, Regex("#version").findAll(out).count(), out)
    }

    @Test
    fun `renames every main`() {
        val out = remap(
            """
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
        )
        assertRemapped(out)
        assertEquals(1, Regex("void main\\(").findAll(out).count(), out)
        assertEquals(2, Regex("void polydium_glMain\\(\\)").findAll(out).count(), out)
    }

    @Test
    fun `line comment above version`() {
        assertRemapped(remap("// Faithless clouds\n#version 150\nvoid main() { gl_Position = vec4(0.0); }\n"))
    }

    @Test
    fun `comment after version on the same line`() {
        assertRemapped(remap("#version 150 // core\nvoid main() { gl_Position = vec4(0.0); }\n"))
    }

    @Test
    fun `block comment around version`() {
        assertRemapped(remap("/* header\n#version 330\n*/\n#version 150\nvoid main() { gl_Position = vec4(0.0); }\n"))
    }

    @Test
    fun `main prototype is renamed too`() {
        val out = remap("#version 150\nvoid main();\nvoid main() { gl_Position = vec4(0.0); }\n")
        assertRemapped(out)
        assertEquals(2, Regex("void polydium_glMain\\(\\)").findAll(out).count(), out)
    }

    @Test
    fun `no version directive`() {
        assertRemapped(remap("void main() { gl_Position = vec4(0.0); }\n"))
    }

    @Test
    fun `leaves shaders without main alone`() {
        val relaxed = GlslRelaxer.relax("#version 150\nfloat f() { return 1.0; }\n")
        assertEquals(relaxed, GlslDepthRemap.glToVulkanDepth(relaxed))
    }
}
