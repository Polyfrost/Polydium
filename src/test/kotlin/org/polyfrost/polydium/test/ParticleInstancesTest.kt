package org.polyfrost.polydium.test

//? if >= 26.2 {
import net.minecraft.resources.Identifier
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.lwjgl.system.MemoryUtil
import org.polyfrost.polydium.client.perf.ParticleInstances

class ParticleInstancesTest {
    private val shader = Identifier.withDefaultNamespace("shaders/core/particle.vsh")
    private val source = javaClass.classLoader.getResourceAsStream("assets/minecraft/shaders/core/particle.vsh")!!.reader().readText()

    @Test
    fun `the stock shader is patched and keeps its own code for normal draws`() {
        val patched = ParticleInstances.patchSource(shader, source)
        assertNotEquals(source, patched)
        assertTrue(patched.contains("in vec3 polydium_ParticlePosition;"))
        assertTrue(patched.contains("void main() {\n#ifdef POLYDIUM_PARTICLE_INSTANCES\n    polydium_placeCorner();\n#endif\n"))
        val withoutDefine = patched
            .replace(Regex("#ifdef POLYDIUM_PARTICLE_INSTANCES\n[^#]*#else\n([^#]*)\n#endif"), "$1")
            .replace("\n#ifdef POLYDIUM_PARTICLE_INSTANCES\n    polydium_placeCorner();\n#endif\n", "")
        assertEquals(source, withoutDefine)
    }

    @Test
    fun `other sources are left alone`() {
        assertEquals("$source ", ParticleInstances.patchSource(shader, "$source "))
        assertEquals(source, ParticleInstances.patchSource(Identifier.withDefaultNamespace("shaders/core/terrain.vsh"), source))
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
