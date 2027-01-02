package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.lwjgl.util.shaderc.Shaderc
import org.polyfrost.polydium.vulkan.glsl.GlslRelaxer

class GlslRelaxerTest {
    @Test
    fun `relaxes GL-only patterns`() {
        val out = GlslRelaxer.relax(
            """
            #version 120 compatibility
            #extension GL_NV_gpu_shader5 : require
            uniform sampler2D Sampler0;
            uniform float GameTime;
            uniform vec2 A = vec2(1, 2), B[2];
            layout(location = 3) uniform highp mat4 M;
            layout(shared) uniform Blk { vec4 X; };
            """.trimIndent()
        )

        assertTrue(out.startsWith("#version 150\n"))
        assertTrue(out.contains("#extension GL_NV_gpu_shader5 : enable"))
        assertTrue(out.contains("uniform sampler2D Sampler0;"))
        assertTrue(out.contains("float GameTime = float(0);"))
        assertTrue(out.contains("vec2 A = vec2(1, 2);vec2 B[2] = vec2[2](vec2(0), vec2(0));"))
        assertTrue(out.contains("mat4 M = mat4(0);"))
        assertTrue(out.contains("layout(std140) uniform Blk { vec4 X; };"))
        assertFalse(out.contains("compatibility"))
    }

    @Test
    fun `keeps uniform qualifiers on block members`() {
        val block = "layout(std140) uniform DiscardAlphaBlock {\n    uniform float DiscardAlpha;\n};"
        val out = GlslRelaxer.relax("#version 330\nuniform float Before;\n$block\nuniform float After;\n")

        assertTrue(out.contains(block))
        assertTrue(out.contains("float Before = float(0);"))
        assertTrue(out.contains("float After = float(0);"))
    }

    @Test
    fun `keeps a single version directive when comments follow it`() {
        listOf(
            "#version 450 // core\n",
            "#version 450 /* core */ // pack shader\n",
            "#version 450 /* multi\n  line */\n",
            "/* header\n */ #version 450 /* a */ /* b */\n",
        ).forEach { header ->
            val out = GlslRelaxer.relax(header + "out vec4 c;\nvoid main() { c = vec4(1); }\n")

            assertEquals(1, Regex("#version").findAll(out).count(), header)
            assertTrue(out.startsWith("#version 450\n"), header)
        }
    }

    @Test
    fun `leaves preprocessor directives and shader-defined aliases alone`() {
        val out = GlslRelaxer.relax(
            """
            #version 330
            #define texture2D(s, c) texture(s, c)
            #define UBO uniform
            vec4 color;
            #define packed 3
            layout(std140) uniform Blk { vec4 X; };
            vec4 shadow2D(sampler2DShadow s, vec3 c) { return vec4(texture(s, c)); }
            """.trimIndent()
        )

        assertTrue(out.contains("#undef texture2D\n#line 2\n#define texture2D(s, c)"))
        assertTrue(out.contains("#undef shadow2D\n#define shadow2D polydium_shadow2D\n#line 7\nvec4 shadow2D("))
        assertTrue(out.contains("#define texture2DLod textureLod"))
        assertTrue(out.contains("#define UBO uniform\nvec4 color;"))
        assertTrue(out.contains("#define packed 3\nlayout(std140) uniform Blk"))
    }

    @Test
    fun `resolves macros and keeps comment line splices`() {
        val out = GlslRelaxer.relax(
            """
            #version 150
            #define PACK_SAMPLER sampler2D
            #define COUNT 2
            uniform PACK_SAMPLER Sampler0;
            uniform vec4 palette[COUNT];
            #ifdef LEGACY
            #define texture2D(s, c) texture(s, c)
            #endif
            // spliced \
            uniform float hidden;
            """.trimIndent()
        )

        assertTrue(out.contains("uniform PACK_SAMPLER Sampler0;"))
        assertTrue(out.contains("vec4 palette[COUNT] = vec4[COUNT](vec4(0), vec4(0));"))
        assertTrue(out.contains("#define texture2D texture\n"))
        assertTrue(out.contains("#ifdef LEGACY\n#undef texture2D\n#line 6\n#define texture2D(s, c)"))
        assertFalse(out.contains("hidden"))
    }

    @Test
    fun `handles spliced macros, multi-token type macros and octal sizes`() {
        val out = GlslRelaxer.relax(
            """
            #version 450
            #define DECLARE(T, N) \
                uniform T N;
            #define TEX_TYPE highp sampler2D
            #define TEXT(s) \
                vec4 texture2D(s)
            uniform TEX_TYPE tex;
            uniform vec4 octal[010];
            uniform vec4 hex[0x2u];
            """.trimIndent()
        )

        assertTrue(out.contains("\\\n    uniform T N;"))
        assertTrue(out.contains("uniform TEX_TYPE tex;"))
        assertFalse(out.contains("#undef texture2D"))
        assertEquals(8, Regex("vec4\\(0\\)").findAll(out.substringAfter("vec4 octal").substringBefore(";")).count())
        assertTrue(out.contains("vec4 hex[0x2u] = vec4[0x2u](vec4(0), vec4(0));"))
    }

    @Test
    fun `keeps macro conditions and continued directives intact`() {
        val out = GlslRelaxer.relax(
            """
            #version 150
            #define TEX \
                sampler2D
            uniform TEX tex;
            #ifndef texture2D
            vec4 texture2D(sampler2D s, vec2 c) { return texture(s, c * 2.0); }
            #endif
            #define \
                shadow2D(s, c) vec4(texture(s, c))
            #if defined(shadow2D)
            #undef shadow2D
            #endif
            """.trimIndent()
        )

        assertTrue(out.contains("uniform TEX tex;"))
        assertTrue(out.contains("#ifndef POLYDIUM_DEFINED_texture2D\n#undef texture2D\n#define texture2D polydium_texture2D\n#line 5\nvec4 texture2D("))
        assertTrue(out.contains("#undef shadow2D\n#line 7\n#define     shadow2D(s, c) vec4(texture(s, c))\n#define POLYDIUM_DEFINED_shadow2D(s, c) vec4(texture(s, c))\n#line 8\n\n"))
        assertTrue(out.contains("#if defined(POLYDIUM_DEFINED_shadow2D)"))
        assertTrue(out.contains("#undef shadow2D\n#undef POLYDIUM_DEFINED_shadow2D\n#define shadow2D(s, c) vec4(texture(s, c))\n#line 11\n#endif"))
    }

    @Test
    fun `keeps shader macro values in conditions`() {
        val out = GlslRelaxer.relax(
            """
            #version 150
            #define texture2D 1
            #if texture2D == 1
            #endif
            """.trimIndent()
        )

        assertTrue(out.contains("#define texture2D 1\n#define POLYDIUM_DEFINED_texture2D 1\n"))
        assertTrue(out.contains("#if POLYDIUM_DEFINED_texture2D == 1"))
    }

    @Test
    fun `keeps block comments inside directives and packing macros intact`() {
        val out = GlslRelaxer.relax(
            """
            #version 450
            #define COLOR /* multi
            line */ vec4(1.0)
            #define packed 0
            layout(packed, binding = packed) uniform Globals { vec4 tint; };
            void main() { do texture2D(tex, vec2(0)); while (false); }
            """.trimIndent()
        )

        assertTrue(out.contains("#define COLOR   vec4(1.0)\n\n#define packed 0"))
        assertTrue(out.contains("layout(std140, binding = packed) uniform"))
        assertFalse(out.contains("polydium_texture2D"))
    }

    @Test
    fun `shaders that look for Vulkan take their OpenGL path`() {
        val source = """
            #version 330
            #extension GL_ARB_shader_draw_parameters : enable
            #ifndef VULKAN
            layout(std140) uniform Globals { float GameTime; };
            #endif
            #if defined(GL_ARB_shader_draw_parameters) && !defined(VULKAN)
            #define VERTEX (gl_VertexID - gl_BaseVertexARB)
            #endif
            void main() { gl_Position = vec4(GameTime * float(VERTEX)); }
        """.trimIndent()

        assertEquals("", compile(GlslRelaxer.relax(GlslRelaxer.hideVulkan(source))))
    }

    private fun compile(source: String): String {
        val compiler = Shaderc.shaderc_compiler_initialize()
        val options = Shaderc.shaderc_compile_options_initialize()
        Shaderc.shaderc_compile_options_set_target_env(options, Shaderc.shaderc_target_env_vulkan, Shaderc.shaderc_env_version_vulkan_1_2)
        Shaderc.shaderc_compile_options_set_auto_bind_uniforms(options, true)
        Shaderc.shaderc_compile_options_add_macro_definition(options, "gl_VertexID", "gl_VertexIndex")
        val result = Shaderc.shaderc_compile_into_spv(compiler, source, Shaderc.shaderc_vertex_shader, "test", "main", options)
        try {
            return Shaderc.shaderc_result_get_error_message(result).orEmpty()
        } finally {
            Shaderc.shaderc_result_release(result)
            Shaderc.shaderc_compile_options_release(options)
            Shaderc.shaderc_compiler_release(compiler)
        }
    }
}
