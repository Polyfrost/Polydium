package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test

class TerrainSamplingTest {
    // Only there when the tests run with Sodium
    private val source = javaClass.classLoader.getResourceAsStream("assets/sodium/shaders/blocks/block_layer_opaque.fsh")?.reader()?.readText()

    private val skip = "    if (blendFactor == 0.0) {\n        return sampleNearest(source, uv, pixelSize, du, dv, texelScreenSize);\n    }\n"

    /** What is left when none of Polydium's defines are set. */
    private fun withoutDefines(shader: String) =
        shader.replace(Regex("#ifdef POLYDIUM_\\w+\n.*?#else\n(.*?)#endif\n", RegexOption.DOT_MATCHES_ALL), "$1")

    @Test
    fun `the stock shader is patched and unchanged without the defines`() {
        assumeTrue(source != null)
        val patched = TerrainSampling.patch(source!!)
        assertTrue(patched.contains("#ifdef ${TerrainSampling.ISOTROPIC}\n"))
        assertTrue(patched.contains("return textureLod(source, uv, "))
        assertEquals(!source.contains("uniform bool u_UseRGSS;"), patched.contains("#ifdef ${TerrainSampling.NO_RGSS}\n"))
        assertEquals(source, withoutDefines(patched).replace(skip, ""))
    }

    @Test
    fun `other sources are left alone`() {
        val changed = "${source.orEmpty()} "
        assertEquals(changed, TerrainSampling.patch(changed))
    }
}
//?}
