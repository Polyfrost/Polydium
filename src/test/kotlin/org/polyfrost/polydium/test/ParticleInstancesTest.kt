package org.polyfrost.polydium.test

//? if >= 26.2 {
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.lwjgl.system.MemoryUtil
import org.polyfrost.polydium.client.perf.ParticleInstances

class ParticleInstancesTest {
    private val inputs = "in vec3 Position;\nin vec2 UV0;\nin vec4 Color;\nin ivec2 UV2;"
    private val main = "\n\nvoid main() {\n    gl_Position = vec4(Position, 1.0);\n}\n"

    @Test
    fun `patched shader keeps the vanilla inputs for normal draws`() {
        val patched = ParticleInstances.patch("#version 330\n$inputs$main")
        assertNotNull(patched)
        assertTrue(patched!!.contains("#else\n$inputs\n#endif"))
        assertTrue(patched.contains("void main() {\n#ifdef POLYDIUM_PARTICLE_INSTANCES\n    polydium_placeCorner();\n#endif\n"))
        assertTrue(!patched.contains("layout(location"))
    }

    @Test
    fun `explicit locations are kept`() {
        val located = inputs.lines().withIndex().joinToString("\n") { (i, line) -> "layout(location = $i) $line" }
        val patched = ParticleInstances.patch("#version 330\n$located$main")
        assertTrue(patched!!.contains("layout(location = 5) in ivec2 UV2;"))
        assertTrue(patched.contains("#else\n$located\n#endif"))
    }

    @Test
    fun `added names do not clash with names in the shader`() {
        val patched = ParticleInstances.patch("#version 330\n$inputs\nconst float ParticleSize = 1.0;$main")
        assertEquals(1, Regex("\\bParticleSize\\b").findAll(patched!!).count())
    }

    @Test
    fun `a struct member named Position keeps its name`() {
        val patched = ParticleInstances.patch("#version 330\nstruct Vert { vec3 Position; };\n$inputs$main")
        assertTrue(patched!!.contains("in vec3 polydium_ParticlePosition;"))
        assertTrue(!patched.contains("#define"))
    }

    @Test
    fun `code on the same line as main stays outside the directive`() {
        val patched = ParticleInstances.patch("#version 330\n$inputs\nout vec4 tint;\nvoid main() { tint = Color; }\n")
        assertTrue(patched!!.contains("#endif\n tint = Color; }"))
    }

    @Test
    fun `other shaders are left alone`() {
        assertNull(ParticleInstances.patch("#version 330\nin vec3 Position;\nin vec4 Color;$main"))
        assertNull(ParticleInstances.patch("#version 330\n$inputs\n\nvoid main() {\n    int i = gl_VertexIndex;\n}\n"))
    }

    @Test
    fun `a commented out main leaves the shader alone`() {
        assertNull(ParticleInstances.patch("#version 330\n$inputs\n// void main() { old entry point }$main"))
        assertNull(ParticleInstances.patch("#version 330\n$inputs\n/* void main() { */\nvoid main()\n{\n}\n"))
    }

    @Test
    fun `one record per particle`() {
        val floats = FloatArray(24) { it + 0.5f }
        val ints = intArrayOf(0x11223344, 7, 0x55667788, 9)
        val out = MemoryUtil.memAlloc(2 * ParticleInstances.STRIDE)
        try {
            assertEquals(ParticleInstances.STRIDE, ParticleInstances.FORMAT.vertexSize)
            ParticleInstances.write(floats, ints, 2, MemoryUtil.memAddress(out))
            for (particle in 0 until 2) {
                val at = particle * ParticleInstances.STRIDE
                for (i in 0 until 12) assertEquals(floats[particle * 12 + i], out.getFloat(at + i * 4))
                assertEquals(ints[particle * 2 + 1], out.getInt(at + 52))
            }
            assertEquals(0x11443322, out.getInt(48))
        } finally {
            MemoryUtil.memFree(out)
        }
    }
}
//?}
