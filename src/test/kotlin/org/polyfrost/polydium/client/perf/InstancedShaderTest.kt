package org.polyfrost.polydium.client.perf

//? if >= 26.2 {
import net.minecraft.SharedConstants
import net.minecraft.client.renderer.ShaderDefines
import net.minecraft.server.Bootstrap
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.util.shaderc.Shaderc
import org.lwjgl.util.spvc.Spvc
import java.nio.ByteBuffer

// With the game's own compilers, options and includes, for every set of defines a supported pipeline has
class InstancedShaderTest {
    companion object {
        private const val VULKAN_1_2 = 1 shl 22 or (2 shl 12)
        private const val GLSL_330 = 330
        private val INCLUDE = Regex("""#(?:include|moj_import) <minecraft:(\w+\.glsl)>""")
        private val VERSION = Regex("""#version \d+""")
        private val OUTPUT = Regex("""^(?:layout\(location = \d+\) )?out .*;$""")

        @JvmStatic
        @BeforeAll
        fun bootstrap() {
            SharedConstants.tryDetectVersion()
            Bootstrap.bootStrap()
        }
    }

    private val shader = InstancedPipelines.VERTEX_SHADER.let { "assets/${it.namespace}/shaders/${it.path}.vsh" }
    private val pipelines by lazy { supportedPipelines() }

    private fun read(path: String) = checkNotNull(javaClass.classLoader.getResource(path)) { path }.readText()

    // Includes have a version line of their own on 26.2, which the game drops
    private fun source(path: String): String = INCLUDE.replace(read(path)) { source("assets/minecraft/shaders/include/${it.groupValues[1]}").replace(VERSION, "") }

    private fun compile(source: String, kind: Int, defines: ShaderDefines, vulkan: Boolean, check: (ByteBuffer) -> Unit) {
        val compiler = Shaderc.shaderc_compiler_initialize()
        val options = Shaderc.shaderc_compile_options_initialize()
        Shaderc.shaderc_compile_options_set_target_env(options, Shaderc.shaderc_target_env_vulkan, VULKAN_1_2)
        Shaderc.shaderc_compile_options_set_auto_bind_uniforms(options, true)
        Shaderc.shaderc_compile_options_set_auto_map_locations(options, true)
        if (vulkan) Shaderc.shaderc_compile_options_add_macro_definition(options, "RENDERPEARL_DEPTH_IS_ZERO_TO_ONE", "")
        defines.values().forEach { (name, value) -> Shaderc.shaderc_compile_options_add_macro_definition(options, name, value) }
        defines.flags().forEach { Shaderc.shaderc_compile_options_add_macro_definition(options, it, "") }
        val result = Shaderc.shaderc_compile_into_spv(compiler, source, kind, "shader", "main", options)
        try {
            assertEquals(Shaderc.shaderc_compilation_status_success, Shaderc.shaderc_result_get_compilation_status(result), Shaderc.shaderc_result_get_error_message(result))
            check(checkNotNull(Shaderc.shaderc_result_get_bytes(result)))
        } finally {
            Shaderc.shaderc_result_release(result)
            Shaderc.shaderc_compile_options_release(options)
            Shaderc.shaderc_compiler_release(compiler)
        }
    }

    private fun toOpenGl(spirv: ByteBuffer): String = MemoryStack.stackPush().use { stack ->
        val pointer = stack.callocPointer(1)
        assertEquals(Spvc.SPVC_SUCCESS, Spvc.spvc_context_create(pointer))
        val context = pointer.get(0)
        try {
            val words = spirv.asIntBuffer()
            assertEquals(Spvc.SPVC_SUCCESS, Spvc.spvc_context_parse_spirv(context, words, words.remaining().toLong(), pointer))
            assertEquals(Spvc.SPVC_SUCCESS, Spvc.spvc_context_create_compiler(context, Spvc.SPVC_BACKEND_GLSL, pointer.get(0), Spvc.SPVC_CAPTURE_MODE_COPY, pointer))
            val compiler = pointer.get(0)
            Spvc.spvc_compiler_create_compiler_options(compiler, pointer)
            val options = pointer.get(0)
            Spvc.spvc_compiler_options_set_uint(options, Spvc.SPVC_COMPILER_OPTION_GLSL_VERSION, GLSL_330)
            Spvc.spvc_compiler_options_set_bool(options, Spvc.SPVC_COMPILER_OPTION_GLSL_ES, false)
            Spvc.spvc_compiler_options_set_bool(options, Spvc.SPVC_COMPILER_OPTION_GLSL_ENABLE_420PACK_EXTENSION, false)
            assertEquals(Spvc.SPVC_SUCCESS, Spvc.spvc_compiler_install_compiler_options(compiler, options))
            assertEquals(Spvc.SPVC_SUCCESS, Spvc.spvc_compiler_compile(compiler, pointer), Spvc.spvc_context_get_last_error_string(context))
            MemoryUtil.memUTF8(pointer.get(0))
        } finally {
            Spvc.spvc_context_destroy(context)
        }
    }

    @Test
    fun `compiles for Vulkan and OpenGL`() {
        assertTrue(pipelines.isNotEmpty())
        val source = source(shader)
        for (defines in pipelines.map { it.shaderDefines }.distinct()) {
            compile(source, Shaderc.shaderc_vertex_shader, defines, vulkan = true) { assertTrue(it.hasRemaining()) }
            compile(source, Shaderc.shaderc_vertex_shader, defines, vulkan = false) {
                val glsl = toOpenGl(it)
                assertTrue("invariant gl_Position" in glsl, glsl)
                assertTrue("samplerBuffer ModelParts" in glsl, glsl)
            }
        }
    }

    //? if >= 26.2 {
    @Test
    fun `the item shader compiles too`() {
        val path = ItemMeshPipelines.VERTEX_SHADER.let { "assets/${it.namespace}/shaders/${it.path}.vsh" }
        for (defines in itemMeshPipelines().map { it.shaderDefines }) {
            for (vulkan in listOf(true, false)) {
                // The game does this before 26.3
                val source = source(path)/*? if < 26.3 {*//*.replace("gl_VertexID", "gl_VertexIndex")*//*?}*/
                compile(source, Shaderc.shaderc_vertex_shader, defines, vulkan) {
                    val glsl = toOpenGl(it)
                    assertTrue("invariant gl_Position" in glsl, glsl)
                    assertTrue("isamplerBuffer ItemQuads" in glsl, glsl)
                }
            }
        }
    }

    @Test
    fun `the item shader hands over what the vanilla one does`() {
        fun outputs(path: String) = read(path).lines().map { it.trim() }.filter(OUTPUT::matches).toSet()
        assertEquals(outputs("assets/minecraft/shaders/core/item.vsh"), outputs(ItemMeshPipelines.VERTEX_SHADER.let { "assets/${it.namespace}/shaders/${it.path}.vsh" }))
    }
    //?}

    @Test
    fun `hands the fragment shader what the vanilla vertex shader does`() {
        fun outputs(path: String) = read(path).lines().map { it.trim() }.filter(OUTPUT::matches)
        assertEquals(outputs("assets/minecraft/shaders/core/entity.vsh"), outputs(shader))
    }
}
//?}
