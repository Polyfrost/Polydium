package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.lwjgl.util.shaderc.Shaderc
//? if < 26.2
//import org.polyfrost.polydium.vulkan.glsl.GlslRelaxer
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Patches and compiles the real shaders: Sodium's from the jar Polydium builds against, and Polydium's own.
 */
class TerrainRgssTest {
    private val sodium = resource("/assets/sodium/shaders/blocks/block_layer_opaque.fsh")
    private val nearestOnly = "    if (blendFactor == 0.0) {\n        return sampleNearest(source, uv, pixelSize, du, dv, texelScreenSize);\n    }\n"
    private val rgssOnly = "    if (blendFactor == 1.0) {\n        return rgssColor;\n    }\n"

    private fun assertSkips(source: String) {
        val order = listOf("float blendFactor = smoothstep(", nearestOnly, "rgssColor *= 0.25;", rgssOnly, "vec4 nearestColor = sampleNearest(", "return mix(nearestColor, rgssColor, blendFactor);")
        order.forEach { assertEquals(1, source.split(it).size - 1, it) }
        assertEquals(order, order.sortedBy { source.indexOf(it) })
        // Nothing after the branch may need neighbouring pixels, up to the end of sampleRGSS
        assertFalse(Regex("""\b(dFd[xy]|fwidth|texture)\w*\s*\(""").containsMatchIn(source.substringAfter(rgssOnly).substringBefore("}")))
    }

    @Test
    fun `leaves out the samples without weight and changes nothing else`() {
        val patched = TerrainRgss.patch(sodium)
        assertSkips(patched)
        assertEquals(sodium, patched.replace(nearestOnly, "").replace(rgssOnly, ""))
        assertEquals(patched, TerrainRgss.patch(sodium.replace("\n", "\r\n")))
    }

    @Test
    fun `leaves a changed blend alone`() {
        val changed = sodium.replace("mix(nearestColor, rgssColor, blendFactor)", "mix(nearestColor, rgssColor, blendFactor * 0.5)")
        assertFalse(changed == sodium)
        assertFalse(TerrainRgss.patch(changed).contains(rgssOnly))
    }

    @Test
    fun `leaves a shader with implicit derivatives alone`() {
        for (call in listOf("texture($1, uv)", "texture ($1, uv)", "textureOffset($1, uv, ivec2(0))")) {
            val changed = sodium.replace(Regex("""textureGrad\((\w+), uv, du, dv\)"""), call)
            assertFalse(changed == sodium)
            assertEquals(changed, TerrainRgss.patch(changed), call)
        }
    }

    @Test
    fun `the patched shader compiles in every variant and samples the same way`() {
        for (defines in variants)
            assertEquals(implicitOps(compile(sodium, defines)), implicitOps(compile(TerrainRgss.patch(sodium), defines)), "$defines")
    }

    //? if < 26.2 {
    /*@Test
    fun `the own Vulkan shader has the same skips`() {
        val own = resource("/assets/polydium/shaders/sodium/block_layer_opaque.fsh")
        assertSkips(own)
        for (defines in listOf(listOf(), listOf("ALPHA_CUTOUT=0.5"), listOf("ALPHA_CUTOUT=0.01")))
            assertTrue(compile(GlslRelaxer.relax(inline(own)), defines, true).isNotEmpty())
    }
    *///?}

    //? if >= 26.3 {
    private val oit get() = listOf(
        "ALPHA_CUTOUT=0.01", "OIT",
        //? if >= 26.4 {
        "OIT_NUMBER_OF_DEPTH_BINS=8", "OIT_TRANSMITTANCE_TARGET_COUNT=2",
        //?} else
        //"OIT_WAVELET_RANK=2", "OIT_COEFF_COUNT=8", "OIT_COEFF_ATTACHMENT_COUNT=2",
    )
    private val variants = listOf(listOf(), listOf("ALPHA_CUTOUT=0.5"), listOf("ALPHA_CUTOUT=0.01"), listOf("USE_FOG", "USE_VERTEX_COMPRESSION"),
        oit + listOf("OIT_ALPHA_ONLY", "OIT_DEPTH_BOUNDS"), oit + listOf("OIT_ALPHA_ONLY", "OIT_TRANSMITTANCE"), oit + "OIT_ACCUMULATE")
    //?} else if >= 26.2 {
    /*private val variants = listOf(listOf(), listOf("ALPHA_CUTOUT=0.5"), listOf("ALPHA_CUTOUT=0.01"), listOf("USE_FOG", "USE_VERTEX_COMPRESSION"))
    *///?} else
    //private val variants = listOf(listOf("USE_FOG"), listOf("USE_FOG", "USE_FRAGMENT_DISCARD"))

    private fun resource(path: String) = javaClass.getResourceAsStream(path)!!.use { it.readBytes().decodeToString() }.replace("\r\n", "\n")

    private fun inline(source: String): String = Regex("""^\s*#(?:include|import|moj_import) <(\w+):([\w/]+\.glsl)>.*$""", RegexOption.MULTILINE).replace(source) {
        val (namespace, path) = it.destructured
        val file = if (path.startsWith("include/")) path else "include/$path"
        Regex.escapeReplacement(inline(resource("/assets/$namespace/shaders/$file"))).replace("\\$", "$").replace("\\\\", "\\") + "\n"
    }

    /**
     * To SPIR-V with the game's settings; Sodium 0.8's shader is GL-only, so it is compiled for OpenGL.
     */
    private fun compile(source: String, defines: List<String>, vulkan: Boolean = "<sodium:globals.glsl>" in source): IntArray {
        val compiler = Shaderc.shaderc_compiler_initialize()
        val options = Shaderc.shaderc_compile_options_initialize()
        if (vulkan) Shaderc.shaderc_compile_options_set_target_env(options, Shaderc.shaderc_target_env_vulkan, 4202496)
        else Shaderc.shaderc_compile_options_set_target_env(options, Shaderc.shaderc_target_env_opengl, Shaderc.shaderc_env_version_opengl_4_5)
        Shaderc.shaderc_compile_options_set_auto_bind_uniforms(options, true)
        Shaderc.shaderc_compile_options_set_auto_map_locations(options, true)
        for (define in defines) Shaderc.shaderc_compile_options_add_macro_definition(options, define.substringBefore('='), define.substringAfter('=', ""))
        val result = Shaderc.shaderc_compile_into_spv(compiler, inline(source), Shaderc.shaderc_fragment_shader, "terrain.fsh", "main", options)
        try {
            assertEquals(Shaderc.shaderc_compilation_status_success, Shaderc.shaderc_result_get_compilation_status(result)) {
                "$defines: ${Shaderc.shaderc_result_get_error_message(result)}"
            }
            val bytes: ByteBuffer = Shaderc.shaderc_result_get_bytes(result)!!.order(ByteOrder.nativeOrder())
            return IntArray(bytes.remaining() / 4) { bytes.getInt(it * 4) }
        } finally {
            Shaderc.shaderc_result_release(result)
            Shaderc.shaderc_compile_options_release(options)
            Shaderc.shaderc_compiler_release(compiler)
        }
    }

    /**
     * Counts what needs neighbouring pixels: OpImageSample*Implicit* (87, 89, 91, 93) and OpDPdx..OpFwidthCoarse (207-215).
     */
    private fun implicitOps(spirv: IntArray) = generateSequence(5) { at -> (at + (spirv[at] ushr 16)).takeIf { it < spirv.size } }
        .map { spirv[it] and 0xFFFF }.filter { it in setOf(87, 89, 91, 93) || it in 207..215 }.groupingBy { it }.eachCount()
}
//?}
