package org.polyfrost.polydium.gl

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.lwjgl.opengl.GL20C
import org.lwjgl.opengl.GL43C
import org.lwjgl.util.spvc.Spv

class GlslTest {
    // glslang drops some of these on the way to SPIR-V, and Flywheel sets its bindings with macros
    @Test
    fun `declarations behind macros keep their locations, bindings, and initial values`() {
        val glsl = Glsl(GL43C.GL_COMPUTE_SHADER, """
            #version 430
            #define INPUT 1
            #define OUTPUT (INPUT + 2)
            #define SCALE_LOCATION 7
            #define WRONG 0
            layout(local_size_x = 1) in;
            #if WRONG
            layout(std430, binding = 6) buffer Input { uint a[]; };
            #else
            layout(std430, binding = INPUT) restrict readonly buffer Input { uint a[]; };
            #endif
            layout(std430, binding = OUTPUT) writeonly buffer Output { uint b[]; };
            layout(std430) buffer Unbound { uint c[]; };
            layout(location = SCALE_LOCATION) uniform uint Scale = 3u;
            void main() { b[0] = a[0] * Scale + c[0]; }
        """.trimIndent())

        assertEquals(setOf("Input", "Output"), glsl.bound)
        assertEquals(mapOf("Input" to 1, "Output" to 3), glsl.spirv.variables.filter { it.name() in glsl.bound }.associate { it.name() to glsl.spirv.words[it.decoration()] })
        assertEquals(mapOf("Scale" to 7), glsl.locations)
        assertArrayEquals(doubleArrayOf(3.0), glsl.initialValues["Scale"])
    }

    @Test
    fun `old versions get the functions that drivers offer in them`() {
        assertDoesNotThrow { Glsl(GL20C.GL_FRAGMENT_SHADER, "#version 150\nin vec2 uv;\nout vec4 color;\nvoid main() { color = vec4(dFdxFine(uv.x)); }\n") }
        assertDoesNotThrow { Glsl(GL20C.GL_VERTEX_SHADER, "#version 330\nvoid main() { gl_Position = vec4(gl_InstanceID); }\n") }
    }

    // Vulkan drivers may crash on two inputs with the same built-in
    @Test
    fun `shaders that use the base instance next to gl_InstanceID declare it once`() {
        val words = Glsl(GL20C.GL_VERTEX_SHADER, "#version 460\nvoid main() { gl_Position = vec4(gl_InstanceID, gl_BaseInstance, 0, 1); }\n").spirv.words
        assertEquals(1, (0..words.size - 4).count { words[it] == (4 shl 16 or Spv.SpvOpDecorate) && words[it + 2] == Spv.SpvDecorationBuiltIn && words[it + 3] == Spv.SpvBuiltInBaseInstance })
    }
}
