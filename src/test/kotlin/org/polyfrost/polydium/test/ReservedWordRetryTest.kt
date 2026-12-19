package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.lwjgl.system.MemoryUtil
import org.lwjgl.util.shaderc.Shaderc
import org.lwjgl.util.shaderc.ShadercIncludeResolve
import org.lwjgl.util.shaderc.ShadercIncludeResult
import org.lwjgl.util.shaderc.ShadercIncludeResultRelease
import org.polyfrost.polydium.client.ReservedWordRetry

class ReservedWordRetryTest {
    private var compiles = 0

    private fun compile(body: String, include: String = "", version: Int = 330): String? {
        val source = MemoryUtil.memUTF8("#version $version\n#extension GL_GOOGLE_include_directive : enable\nout vec4 o;\n$body\n", false)
        val file = MemoryUtil.memUTF8("test")
        val main = MemoryUtil.memUTF8("main")
        val content = MemoryUtil.memUTF8(include, false)
        val included = ShadercIncludeResult.calloc().source_name(file).content(content)
        val resolve = ShadercIncludeResolve.create { _, _, _, _, _ -> included.address() }
        val release = ShadercIncludeResultRelease.create { _, _ -> }
        val compiler = Shaderc.shaderc_compiler_initialize()
        val options = Shaderc.shaderc_compile_options_initialize()
        Shaderc.shaderc_compile_options_set_target_env(options, 0, 4202496)
        Shaderc.shaderc_compile_options_set_auto_bind_uniforms(options, true)
        Shaderc.shaderc_compile_options_set_auto_map_locations(options, true)
        Shaderc.shaderc_compile_options_set_include_callbacks(options, resolve, release, 0L)
        compiles = 0
        val result = ReservedWordRetry.compile(options) {
            compiles++
            Shaderc.shaderc_compile_into_spv(compiler, source, Shaderc.shaderc_fragment_shader, file, main, it)
        }
        val error = if (Shaderc.shaderc_result_get_compilation_status(result) == 0) null else Shaderc.shaderc_result_get_error_message(result)
        Shaderc.shaderc_result_release(result)
        Shaderc.shaderc_compile_options_release(options)
        Shaderc.shaderc_compiler_release(compiler)
        resolve.free()
        release.free()
        included.free()
        listOf(source, file, main, content).forEach(MemoryUtil::memFree)
        return error
    }

    @Test
    fun `compiles reserved words used as names`() {
        for (word in listOf("active", "filter", "input", "output", "common", "partition", "half")) {
            assertNull(compile("in vec4 v_$word; void main() { vec4 $word = v_$word; o = $word; }"), word)
        }
        assertNull(compile("struct S { float input; };\nvoid main() { S s; s.input = 1.0; float active = s.input; float filter = active; o = vec4(filter); }"))
        assertNull(compile("void main() { float resource = 1.0; o = vec4(resource); }", version = 450))
    }

    @Test
    fun `compiles valid shaders once`() {
        assertNull(compile("layout(std140) uniform resource { vec4 color; };\n#define half float\nvoid main() { half a = 1.0; o = color * a; }"))
        assertEquals(1, compiles)
    }

    @Test
    fun `renames across includes`() {
        assertNull(compile("#include <a>\nvoid main() { o = vec4(active()); }", "float active() { return 1.0; }\n"))
        assertNull(compile("#include <a>\nvoid main() { float tex_input = 1.0; float active = GET(input); o = vec4(active); }", "#define GET(x) tex_##x\n"))
        assertNull(compile("#include <a>\nvoid main() { half active = 1.0; o = vec4(active); }", "#define half float\n"))
    }

    @Test
    fun `renames beside token pasting`() {
        assertNull(compile("#define CAT(a, b) a##b\nvoid main() { float active = 1.0; float xy = active; o = vec4(CAT(x, y)); }"))
    }

    @Test
    fun `reports the first error when renaming does not help`() {
        val error = compile("void main() { double d = 1.0; o = vec4(d); }")
        assertTrue(error!!.contains("'double' : Reserved word"), error)
    }
}
