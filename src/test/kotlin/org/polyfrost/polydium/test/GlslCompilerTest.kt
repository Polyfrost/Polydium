package org.polyfrost.polydium.test

import com.mojang.renderpearl.api.pipeline.ShaderType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.vulkan.glsl.GlslCompiler
import org.polyfrost.polydium.vulkan.glsl.GlslRelaxer
import org.polyfrost.polydium.vulkan.glsl.IntermediaryShaderModule
import java.util.UUID

class GlslCompilerTest {
    @Test
    fun `shaders that look for Vulkan take their OpenGL path`() {
        val source = """
            #extension GL_ARB_shader_draw_parameters : enable
            #ifndef VULKAN
            layout(std140) uniform Globals { float GameTime; };
            #endif
            #if defined(GL_ARB_shader_draw_parameters) && !defined(VULKAN)
            #define VERTEX (gl_VertexID - gl_BaseVertexARB)
            #endif
            void main() { gl_Position = vec4(GameTime * float(VERTEX)); }
        """.trimIndent()

        compile(GlslRelaxer.hideVulkan("#version 330\n$source")) {}
        compile(GlslRelaxer.hideVulkan(source)) {}
    }

    @Test
    fun `draw parameters work beside reserved words used as names`() {
        val source = """
            #version 330
            #extension GL_ARB_shader_draw_parameters : enable
            void main() { float active = float(gl_BaseVertexARB); gl_Position = vec4(active); }
        """.trimIndent()

        compile(source) {}
    }

    @Test
    fun `unused draw parameters leave the GLSL version alone`() {
        val source = """
            #version 330
            void main() {
                float sample = 1.0;
                #ifdef DRAW_PARAMETERS
                sample = float(gl_BaseVertexARB);
                #endif
                gl_Position = vec4(sample);
            }
        """.trimIndent()

        compile(source) {}
    }

    @Test
    fun `a shader without one of the attributes still reads the ones after it from their own place`() {
        val source = """
            #version 330
            in vec3 Position;
            in ivec2 UV2;
            in vec3 Normal;
            void main() { gl_Position = vec4(Position + Normal, float(UV2.x)); }
        """.trimIndent()

        compile(source) { shader ->
            shader.rebind(listOf("Position", "UV1", "UV2", "Normal"), emptyList(), false)
            assertEquals(mapOf("Position" to 0, "UV2" to 2, "Normal" to 3), locations(shader))
        }
    }

    @Test
    fun `attributes under another name take the places nothing else reads`() {
        val source = """
            #version 330
            layout(location = 0) in vec3 Position;
            layout(location = 1) in vec4 Tint;
            layout(location = 2) in vec2 UV0;
            layout(location = 3) in vec3 Direction;
            void main() { gl_Position = vec4(Position + Direction, 1.0) * Tint + UV0.xyxy; }
        """.trimIndent()

        compile(source) { shader ->
            shader.rebind(listOf("Position", "Color", "UV0", "Normal"), emptyList(), false)
            assertEquals(mapOf("Position" to 0, "Tint" to 1, "UV0" to 2, "Direction" to 3), locations(shader))

            // pipelines with different vertex formats share the shader
            shader.rebind(listOf("Position", "Direction", "UV0", "Tint"), emptyList(), false)
            shader.rebind(listOf("Position", "Color", "UV0", "Normal"), emptyList(), false)
            assertEquals(mapOf("Position" to 0, "Tint" to 1, "UV0" to 2, "Direction" to 3), locations(shader))
        }
    }

    private fun compile(source: String, check: (IntermediaryShaderModule) -> Unit) {
        // the name is part of the key of the SPIR-V cache, which outlives the test run
        GlslCompiler().use { it.createIntermediary("test-${UUID.randomUUID()}", source, ShaderType.VERTEX).use(check) }
    }

    private fun locations(shader: IntermediaryShaderModule): Map<String, Int> {
        val spirv = checkNotNull(shader.spirv).asIntBuffer()
        return shader.inputs.associate { it.name to spirv.get(it.locationOffset) }
    }
}
