package org.polyfrost.polydium.vulkan.glsl

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.util.shaderc.Shaderc
import org.lwjgl.util.spvc.Spvc
import org.lwjgl.util.spvc.SpvcReflectedResource
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries

class SpirvReflectionTest {
    private data class Entry(val name: String, val offset: Int, val extra: Int)

    @Test
    fun `matches spvc on vertex shader`() = assertMatchesSpvc(
        """
        #version 150
        layout(std140) uniform DynamicTransforms {
            mat4 ModelViewMat;
            vec4 ColorModulator;
        };
        layout(std140) uniform Projection { mat4 ProjMat; } proj;
        uniform sampler2D Sampler0;
        uniform sampler2D Sampler2[2];
        in vec3 Position;
        in vec4 Color;
        in ivec2 UV2;
        in uvec4 Bones;
        in int Flags;
        out vec4 vertexColor;
        out vec2 texCoord0;
        flat out int flags;
        void main() {
            gl_Position = proj.ProjMat * ModelViewMat * vec4(Position, 1.0) + vec4(float(gl_VertexIndex));
            vertexColor = Color * ColorModulator * texelFetch(Sampler2[1], UV2 / 16, 0) * texture(Sampler0, vec2(Bones.xy));
            texCoord0 = vec2(UV2);
            flags = Flags;
        }
        """.trimIndent(),
        Shaderc.shaderc_vertex_shader,
    )

    @Test
    fun `matches spvc on fragment shader`() = assertMatchesSpvc(
        """
        #version 150
        layout(std140) uniform Fog { vec4 FogColor; float FogStart; };
        uniform sampler2D Sampler0;
        uniform samplerCube Sky;
        uniform sampler3D Volume;
        uniform isamplerBuffer Lookup;
        uniform usampler2D Ids;
        in vec4 vertexColor;
        in vec2 texCoord0;
        flat in int flags;
        out vec4 fragColor;
        out vec4 extra;
        void main() {
            vec4 c = texture(Sampler0, texCoord0) * texture(Sky, vec3(texCoord0, 1.0)) * texture(Volume, vec3(texCoord0, FogStart));
            c += vec4(texelFetch(Lookup, flags)) + vec4(texture(Ids, texCoord0));
            fragColor = c * vertexColor * FogColor + vec4(gl_FragCoord.z);
            extra = c;
        }
        """.trimIndent(),
        Shaderc.shaderc_fragment_shader,
    )

    @Test
    fun `matches spvc on cached game shaders`() {
        val dir = System.getenv("POLYDIUM_SPIRV_CORPUS")?.let(Path::of)
        assumeTrue(dir != null && dir.isDirectory())
        var compared = 0
        for (file in dir!!.listDirectoryEntries("*.spv")) {
            val bytes = Files.readAllBytes(file)
            val spirv = MemoryUtil.memAlloc(bytes.size - 8).put(bytes, 8, bytes.size - 8).flip()
            if (spirv.order(ByteOrder.LITTLE_ENDIAN).getInt(0) != 0x07230203) {
                MemoryUtil.memFree(spirv)
                continue
            }
            assertMatchesSpvc(spirv, file.fileName.toString(), requireResources = false)
            compared++
        }
        println("SpirvReflection matched spvc on $compared cached shaders")
    }

    @Test
    fun `inputs keep their vertex format location when the shader skips an attribute`() {
        val spirv = compile(
            """
            #version 330
            in vec3 Position;
            in vec2 UV0;
            in ivec2 UV1;
            in ivec2 UV2;
            in vec3 Normal;
            void main() {
                gl_Position = vec4(Position + Normal, float(UV1.x + UV2.x) + UV0.x);
            }
            """.trimIndent(),
            Shaderc.shaderc_vertex_shader,
        )
        IntermediaryShaderModule.createFromSpirv("test", spirv, true).use { module ->
            module.rebind(listOf("Position", "Color", "UV0", "UV1", "UV2", "Normal"), emptyList())
            val words = spirv.asIntBuffer()
            assertEquals(
                mapOf("Position" to 0, "UV0" to 2, "UV1" to 3, "UV2" to 4, "Normal" to 5),
                module.inputs.associate { it.name to words.get(it.locationOffset) },
            )
        }
    }

    private fun assertMatchesSpvc(source: String, kind: Int) = assertMatchesSpvc(compile(source, kind), "test", requireResources = true)

    private fun assertMatchesSpvc(spirv: ByteBuffer, label: String, requireResources: Boolean) {
        try {
            val reflection = SpirvReflection.parse(spirv.asIntBuffer())
            val ours = mapOf(
                "uniform buffers" to reflection.uniformBuffers.map { Entry(it.name, reflection.decorationOffset(it, 33), 0) },
                "sampled images" to reflection.sampledImages.map { Entry(it.name, reflection.decorationOffset(it, 33), reflection.imageDimension(it.typeId)) },
                "stage inputs" to reflection.stageInputs.map { Entry(it.name, reflection.decorationOffset(it, 30), reflection.baseType(it.typeId)) },
                "stage outputs" to reflection.stageOutputs.map { Entry(it.name, reflection.decorationOffset(it, 30), reflection.baseType(it.typeId)) },
            )
            val theirs = spvc(spirv)
            for ((kindName, expected) in theirs) {
                if (requireResources) assertTrue(expected.isNotEmpty() || kindName == "uniform buffers", "spvc found no $kindName")
                assertEquals(expected, ours[kindName], "$label $kindName")
            }
        } finally {
            MemoryUtil.memFree(spirv)
        }
    }

    private fun spvc(spirv: ByteBuffer): Map<String, List<Entry>> = MemoryStack.stackPush().use { stack ->
        val ptr = stack.callocPointer(1)
        val count = stack.callocPointer(1)
        val offset = stack.callocInt(1)
        assertEquals(0, Spvc.spvc_context_create(ptr))
        val context = ptr.get(0)
        try {
            assertEquals(0, Spvc.spvc_context_parse_spirv(context, spirv.asIntBuffer(), (spirv.remaining() / 4).toLong(), ptr))
            val ir = ptr.get(0)
            assertEquals(0, Spvc.spvc_context_create_compiler(context, 0, ir, 1, ptr))
            val compiler = ptr.get(0)
            assertEquals(0, Spvc.spvc_compiler_create_shader_resources(compiler, ptr))
            val resources = ptr.get(0)
            fun list(type: Int, decoration: Int, extra: (SpvcReflectedResource) -> Int): List<Entry> {
                assertEquals(0, Spvc.spvc_resources_get_resource_list_for_type(resources, type, ptr, count))
                val list = SpvcReflectedResource.create(ptr.get(0), count.get(0).toInt())
                return list.map {
                    assertTrue(Spvc.spvc_compiler_get_binary_offset_for_decoration(compiler, it.id(), decoration, offset))
                    Entry(it.nameString(), offset.get(0), extra(it))
                }
            }
            mapOf(
                "uniform buffers" to list(Spvc.SPVC_RESOURCE_TYPE_UNIFORM_BUFFER, 33) { 0 },
                "sampled images" to list(Spvc.SPVC_RESOURCE_TYPE_SAMPLED_IMAGE, 33) {
                    Spvc.spvc_type_get_image_dimension(Spvc.spvc_compiler_get_type_handle(compiler, it.type_id()))
                },
                "stage inputs" to list(Spvc.SPVC_RESOURCE_TYPE_STAGE_INPUT, 30) {
                    Spvc.spvc_type_get_basetype(Spvc.spvc_compiler_get_type_handle(compiler, it.base_type_id()))
                },
                "stage outputs" to list(Spvc.SPVC_RESOURCE_TYPE_STAGE_OUTPUT, 30) {
                    Spvc.spvc_type_get_basetype(Spvc.spvc_compiler_get_type_handle(compiler, it.base_type_id()))
                },
            )
        } finally {
            Spvc.spvc_context_destroy(context)
        }
    }

    private fun compile(source: String, kind: Int): ByteBuffer {
        val compiler = Shaderc.shaderc_compiler_initialize()
        val options = Shaderc.shaderc_compile_options_initialize()
        try {
            Shaderc.shaderc_compile_options_set_target_env(options, 0, 4202496)
            Shaderc.shaderc_compile_options_set_auto_bind_uniforms(options, true)
            Shaderc.shaderc_compile_options_set_auto_map_locations(options, true)
            Shaderc.shaderc_compile_options_set_generate_debug_info(options)
            Shaderc.shaderc_compile_options_set_optimization_level(options, 0)
            val result = Shaderc.shaderc_compile_into_spv(compiler, source, kind, "test", "main", options)
            try {
                assertEquals(0, Shaderc.shaderc_result_get_compilation_status(result), Shaderc.shaderc_result_get_error_message(result))
                val bytes = Shaderc.shaderc_result_get_bytes(result)!!
                return MemoryUtil.memAlloc(bytes.remaining()).put(bytes).flip()
            } finally {
                Shaderc.shaderc_result_release(result)
            }
        } finally {
            Shaderc.shaderc_compile_options_release(options)
            Shaderc.shaderc_compiler_release(compiler)
        }
    }
}
