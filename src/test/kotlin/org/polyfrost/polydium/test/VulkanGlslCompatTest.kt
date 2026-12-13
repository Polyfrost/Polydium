package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.VulkanGlslCompat

class VulkanGlslCompatTest {
    @Test
    fun `strips frag depth redeclarations with qualifiers`() {
        assertEquals("\nvoid main() {}", VulkanGlslCompat.patch("out float gl_FragDepth;\nvoid main() {}"))
        assertEquals("invariant gl_FragDepth;\nvoid main() {}", VulkanGlslCompat.patch("invariant out float gl_FragDepth;\nvoid main() {}"))
        assertEquals("invariant gl_FragDepth;\nvoid main() {}", VulkanGlslCompat.patch("layout(depth_greater) invariant out highp float gl_FragDepth;\nvoid main() {}"))
        assertEquals("invariant gl_FragDepth;\nvoid main() {}", VulkanGlslCompat.patch("invariant gl_FragDepth;\nvoid main() {}"))
        assertEquals("gl_FragDepth = 0.5;", VulkanGlslCompat.patch("gl_FragDepth = 0.5;"))
    }

    @Test
    fun `folds depth range members`() {
        assertEquals("float d = 0.0 + 1.0 * 1.0;", VulkanGlslCompat.patch("float d = gl_DepthRange.near + gl_DepthRange.far * gl_DepthRange . diff;"))
    }

    @Test
    fun `declares depth range after the directive block for macro aliases`() {
        val source = "#version 330\n#extension GL_ARB_x : enable\n#ifdef FOO\n#define DR gl_DepthRange\n#endif\n// c\nout vec4 c;\nvoid main() { c = vec4(DR.near); }\n"
        val patched = VulkanGlslCompat.patch(source)
        assertFalse(patched.contains("gl_DepthRange"), patched)
        assertTrue(patched.contains("#define DR polydium_DepthRange"), patched)
        assertTrue(patched.startsWith("#version 330\n#extension GL_ARB_x : enable\n#ifdef FOO\n#define DR polydium_DepthRange\n#endif\n// c\n#ifndef POLYDIUM_DEPTH_RANGE\n"), patched)
        assertTrue(patched.endsWith("#endif\nout vec4 c;\nvoid main() { c = vec4(DR.near); }\n"), patched)
    }

    @Test
    fun `declares depth range in include sources`() {
        val patched = VulkanGlslCompat.patch("float near_plane() { return gl_DepthRange.near; }\nfloat range() { return f(gl_DepthRange); }\n")
        assertTrue(patched.startsWith("#ifndef POLYDIUM_DEPTH_RANGE\n#define POLYDIUM_DEPTH_RANGE\n"), patched)
        assertTrue(patched.contains("return 0.0;"), patched)
        assertTrue(patched.contains("f(polydium_DepthRange)"), patched)
    }

    @Test
    fun `leaves shaders without depth range alone`() {
        val source = "#version 150\nvoid main() {}\n"
        assertEquals(source, VulkanGlslCompat.patch(source))
    }
}
