package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TerrainSamplingTest {
    private val sample = "vec4 sampleNearest(sampler2D source, vec2 uv, vec2 pixelSize, vec2 du, vec2 dv, vec2 texelScreenSize) {\n" +
        "    uv = (texelCenter + texelOffset) * pixelSize;\n    return textureGrad(source, uv, du, dv);\n}\n"
    private val main = "void main() {\n" +
        "    vec4 color = u_UseRGSS ? sampleRGSS(u_BlockTex, v_TexCoord, u_TexelSize) : sampleNearest(u_BlockTex, v_TexCoord, u_TexelSize);\n}\n"

    /** The lines left when none of Polydium's defines are set. */
    private fun withoutDefines(shader: String): String {
        val kept = StringBuilder()
        var skipping = false
        for (line in shader.lines()) {
            when {
                line.startsWith("#ifdef POLYDIUM_") -> skipping = true
                line == "#else" || line == "#endif" -> skipping = false
                !skipping -> kept.append(line).append('\n')
            }
        }
        return kept.toString().removeSuffix("\n")
    }

    @Test
    fun `both paths depend on their define`() {
        val patched = TerrainSampling.patch(sample + main)
        assertTrue(patched.contains("#ifdef ${TerrainSampling.ISOTROPIC}\n"))
        assertTrue(patched.contains("return textureLod(source, uv, "))
        assertTrue(patched.contains("#ifdef ${TerrainSampling.ISOTROPIC}\n    {\n"))
        assertTrue(patched.contains("#ifdef ${TerrainSampling.NO_RGSS}\n"))
        assertEquals(sample + main, withoutDefines(patched))
    }

    @Test
    fun `a plain RGSS uniform stays in use`() {
        val patched = TerrainSampling.patch("uniform bool u_UseRGSS;\n" + sample.replace("source", "sampler") + main)
        assertTrue(patched.contains("return textureLod(sampler, uv, "))
        assertFalse(patched.contains(TerrainSampling.NO_RGSS))
    }

    @Test
    fun `a helper with the same return is left alone`() {
        val helper = "vec4 helper(sampler2D source, vec2 uv, vec2 du, vec2 dv) {\n    return textureGrad(source, uv, du, dv);\n}\n"
        assertEquals(helper + TerrainSampling.patch(sample + main), TerrainSampling.patch(helper + sample + main))
    }

    @Test
    fun `an unknown shader is left alone`() {
        val shader = "void main() {\n    fragColor = textureGrad(source, uv, du, dv);\n}\n"
        assertEquals(shader, TerrainSampling.patch(shader))
    }
}
//?}
