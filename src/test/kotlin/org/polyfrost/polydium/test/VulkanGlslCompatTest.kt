package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.VulkanGlslCompat

class VulkanGlslCompatTest {
    @Test
    fun `keeps frag depth redeclarations only for versions that accept them`() {
        for (declaration in listOf("out float gl_FragDepth;", "layout(depth_greater) out highp float gl_FragDepth;")) {
            assertEquals("#if __VERSION__ >= 420\n$declaration\n#endif\n\nvoid main() {}", VulkanGlslCompat.patch("$declaration\nvoid main() {}"))
        }
        for (declaration in listOf("invariant out float gl_FragDepth;", "layout(depth_greater) invariant out highp float gl_FragDepth;")) {
            assertEquals(
                "in vec2 uv;\n#if __VERSION__ >= 420\n  $declaration\n#else\ninvariant gl_FragDepth;\n#endif\n\nvoid main() {}",
                VulkanGlslCompat.patch("in vec2 uv;\n  $declaration\nvoid main() {}")
            )
        }
    }

    @Test
    fun `leaves other frag depth uses alone`() {
        for (source in listOf("invariant gl_FragDepth;", "gl_FragDepth = 0.5;", "// out float gl_FragDepth;\n", " #define DEPTH out float gl_FragDepth;\n",
            "#define DEPTH(kind) \\\n    layout(kind) out float gl_FragDepth;\n", "#define DEPTH(kind) \\\r\n    layout(kind) out float gl_FragDepth;\r\n", "/* layout( goes here */ out float gl_FragDepth;\n")) {
            assertEquals(source, VulkanGlslCompat.patch(source))
        }
    }

    @Test
    fun `folds depth range members`() {
        assertEquals("float d = 0.0 + 1.0 * 1.0;", VulkanGlslCompat.patch("float d = gl_DepthRange.near + gl_DepthRange.far * gl_DepthRange . diff;"))
    }

    @Test
    fun `leaves other depth range mentions alone`() {
        assertEquals("camera.gl_DepthRange.near", VulkanGlslCompat.patch("camera.gl_DepthRange.near"))
        val source = "#version 330\n#define near 0.05\n// gl_DepthRange is not used here\nvoid main() {}\n"
        assertEquals(source, VulkanGlslCompat.patch(source))
    }

    @Test
    fun `leaves shaders without depth range alone`() {
        val source = "#version 150\nvoid main() {}\n"
        assertEquals(source, VulkanGlslCompat.patch(source))
    }
}
