package org.polyfrost.polydium.test

import com.mojang.renderpearl.api.pipeline.ShaderType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.vulkan.glsl.GlslCompiler

class VertexInputLocationTest {
    @Test
    fun `a shader without one of the attributes still reads the ones after it from their own place`() {
        val source = """
            #version 330
            in vec3 Position;
            in ivec2 UV2;
            in vec3 Normal;
            void main() { gl_Position = vec4(Position + Normal, float(UV2.x)); }
        """.trimIndent()

        GlslCompiler().use { compiler ->
            compiler.createIntermediary("test", source, ShaderType.VERTEX).use { shader ->
                shader.rebind(listOf("Position", "UV1", "UV2", "Normal"), emptyList())

                val spirv = checkNotNull(shader.spirv).asIntBuffer()
                assertEquals(
                    mapOf("Position" to 0, "UV2" to 2, "Normal" to 3),
                    shader.inputs.associate { it.name to spirv.get(it.locationOffset) }
                )
            }
        }
    }
}
