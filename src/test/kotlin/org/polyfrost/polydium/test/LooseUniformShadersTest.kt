package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.LooseUniformShaders
import org.polyfrost.polydium.client.LooseUniformShaders.Layer

class LooseUniformShadersTest {
    private val oldVertex = """
        #version 150

        in vec3 Position;
        in vec4 Color;
        in vec2 UV0;

        uniform mat4 ModelViewMat;
        uniform mat4 ProjMat;

        out vec4 vertexColor;
        out vec2 texCoord0;

        void main() {
            gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);

            vertexColor = Color;
            texCoord0 = UV0;
        }
    """.trimIndent()

    private val oldFragment = """
        #version 150

        uniform sampler2D Sampler0;

        uniform vec4 ColorModulator;

        in vec4 vertexColor;
        in vec2 texCoord0;

        out vec4 fragColor;

        void main() {
            vec4 color = texture(Sampler0, texCoord0) * vertexColor;
            if (color.a < 0.1) {
                discard;
            }

            if(color.rgb != vec3(0)){
                color.a = 1;
            }

            fragColor = color * ColorModulator;
        }
    """.trimIndent()

    private fun vertex(source: String) = LooseUniformShaders.isBroken("shaders/core/a.vsh", source)

    private fun fragment(source: String) = LooseUniformShaders.isBroken("shaders/core/a.fsh", source)

    @Test
    fun `detects a pair with loose uniforms`() {
        assertTrue(vertex(oldVertex))
        assertTrue(fragment(oldFragment))
        assertTrue(vertex(oldVertex.replace("\n", "\r\n")))
        assertTrue(vertex("#version 150\n#moj_import <fog.glsl>\nuniform mat4 ModelViewMat, ProjMat;\nvoid main() { gl_Position = ProjMat * vec4(1.0); }\n"))
    }

    @Test
    fun `keeps shaders that import the blocks`() {
        val imports = "#version 330\n#moj_import <minecraft:dynamictransforms.glsl>\n#moj_import <minecraft:projection.glsl>\n"
        assertFalse(vertex(imports + "in vec3 Position;\nvoid main() { gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0); }\n"))
        assertFalse(fragment(imports + "uniform sampler2D Sampler0;\nout vec4 fragColor;\nvoid main() { fragColor = vec4(1.0) * ColorModulator; }\n"))
    }

    @Test
    fun `keeps shaders that declare the blocks`() {
        assertFalse(vertex("#version 330\nlayout(std140) uniform Projection {\n    mat4 ProjMat;\n};\nvoid main() { gl_Position = ProjMat * vec4(1.0); }\n"))
        assertFalse(fragment("#version 330\nlayout(std140) uniform DynamicTransforms {\n    uniform mat4 ModelViewMat;\n    uniform vec4 ColorModulator;\n    vec3 ModelOffset;\n};\nvoid main() { fragColor = color * ColorModulator; }\n"))
    }

    @Test
    fun `keeps shaders that can draw without the uniform`() {
        assertFalse(fragment("uniform vec4 ColorModulator;\nvoid main() { fragColor = color; }\n"))
        assertFalse(fragment("uniform vec4 ColorModulator;\nvoid main() { fragColor = color; /* color * ColorModulator */ }\n"))
        assertFalse(fragment("uniform vec4 ColorModulator = vec4(1.0);\nvoid main() { fragColor = color * ColorModulator; }\n"))
        assertFalse(fragment("uniform vec4 ColorModulator;\nvoid main() { fragColor = ColorModulator.a > 0.5 ? color : color * 2.0; }\n"))
        assertFalse(fragment("#ifdef OLD\nuniform vec4 ColorModulator;\n#else\n#moj_import <minecraft:dynamictransforms.glsl>\n#endif\nvoid main() { fragColor = color * ColorModulator; }\n"))
        assertFalse(vertex("// uniform mat4 ProjMat;\nvoid main() { gl_Position = ProjMat * vec4(1.0); }\n"))
    }

    @Test
    fun `ignores other files`() {
        assertFalse(LooseUniformShaders.isBroken("shaders/include/a.glsl", oldVertex))
    }

    private fun layer(pack: String, broken: Boolean = false) = Layer(pack, broken, pack)

    @Test
    fun `drops both shaders of a pack when one is broken`() {
        assertEquals(
            mapOf("vsh" to "vanilla", "fsh" to "vanilla"),
            LooseUniformShaders.pick(mapOf("vsh" to listOf(layer("vanilla"), layer("old", true)), "fsh" to listOf(layer("vanilla"), layer("old"))))
        )
    }

    @Test
    fun `falls back to the next working pack`() {
        assertEquals(
            mapOf("vsh" to "modern", "fsh" to "modern"),
            LooseUniformShaders.pick(
                mapOf(
                    "vsh" to listOf(layer("vanilla"), layer("modern"), layer("old", true)),
                    "fsh" to listOf(layer("vanilla"), layer("modern"), layer("older", true), layer("old", true))
                )
            )
        )
    }

    @Test
    fun `gives up when nothing below works`() {
        assertNull(LooseUniformShaders.pick(mapOf("vsh" to listOf(layer("old", true)))))
    }
}
