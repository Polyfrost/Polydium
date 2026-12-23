package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.lwjgl.util.shaderc.Shaderc
import org.polyfrost.polydium.client.PolydiumToggles
//? if < 26.2
//import org.polyfrost.polydium.vulkan.glsl.GlslRelaxer
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Patches and compiles the real shaders: Sodium's from the jar Polydium builds against, and Polydium's own. 26.1 builds
 * against Sodium 0.9, whose shader is only used unpatched there, so it tests Polydium's own.
 */
class RgssFarSkipTest {
    //? if < 26.1 || >= 26.2
    private val sodium = resource("/assets/sodium/shaders/blocks/block_layer_opaque.fsh")
    private val sample = "vec4 nearestColor = sampleNearest("
    private val skip = "if (uint(u_UseRGSS) == 2u && blendFactor == 1.0) {\n        return rgssColor;"

    @AfterEach
    fun restore() {
        PolydiumToggles.rgssFarSkip = true
    }

    //? if < 26.1 || >= 26.2 {
    @Test
    fun `returns the RGSS colour before the nearest sample`() {
        val patched = RgssFarSkip.patch(sodium)
        assertEquals(1, patched.split(skip).size - 1)
        assertTrue(patched.indexOf("rgssColor *= 0.25;") < patched.indexOf(skip))
        assertTrue(patched.indexOf(skip) < patched.indexOf(sample))
        assertTrue(patched.contains("bool(u_UseRGSS) ? sampleRGSS("))
        assertFalse(patched.contains("uniform bool u_UseRGSS;"))
    }

    @Test
    fun `patches CRLF sources the same way`() {
        assertEquals(RgssFarSkip.patch(sodium), RgssFarSkip.patch(sodium.replace("\n", "\r\n")))
    }

    @Test
    fun `leaves the whole source alone when any part has changed`() {
        listOf("sodium:globals.glsl" to "sodium:other.glsl", "uniform bool u_UseRGSS" to "uniform bool u_Rgss", "u_UseRGSS ? " to "u_UseRGSS  ? ",
            "mix(nearestColor, rgssColor, blendFactor)" to "mix(rgssColor, nearestColor, blendFactor)").forEach { (from, to) ->
            val changed = sodium.replace(from, to)
            if (changed != sodium) assertSame(changed, RgssFarSkip.patch(changed))
        }
        val used = sodium.replace("void main() {", "void main() {\n    if (u_UseRGSS) discard;")
        assertFalse(used == sodium)
        assertSame(used, RgssFarSkip.patch(used))
        val patched = RgssFarSkip.patch(sodium)
        assertSame(patched, RgssFarSkip.patch(patched))
    }
    //?}

    @Test
    fun `only retypes an include whose one bool is the flag`() {
        //? if >= 26.2
        assertTrue(RgssFarSkip.onlyFlagIsBool(resource("/assets/sodium/shaders/include/globals.glsl")))
        val block = "layout(std140) uniform Globals {\r\n    vec2 u_TexelSize;\r\n\r\n    bool u_UseRGSS;\r\n};\r\n"
        assertTrue(RgssFarSkip.onlyFlagIsBool(block))
        for (other in listOf("#include <sodium:helpers.glsl>\n$block", block + "bool near(float a) { return a < 1.0; }", block + "float weight() { return u_UseRGSS ? 1.0 : 0.0; }",
            block.replace("bool", "int"), block.replace("vec2", "bool"), "bool u_UseRGSS;"))
            assertFalse(RgssFarSkip.onlyFlagIsBool(other), other)
    }

    @Test
    fun `flag is 2 only with RGSS and the switch on`() {
        assertEquals(2, RgssFarSkip.flag(true))
        assertEquals(0, RgssFarSkip.flag(false))
        PolydiumToggles.rgssFarSkip = false
        assertEquals(1, RgssFarSkip.flag(true))
        assertEquals(0, RgssFarSkip.flag(false))
    }

    //? if < 26.1 || >= 26.2 {
    @Test
    fun `patched Sodium shader compiles in every variant and takes no implicit sample after the branch`() {
        for (defines in variants) {
            val before = compile(sodium, defines)
            val after = compile(RgssFarSkip.patch(sodium), defines)
            assertEquals(implicitOps(before), implicitOps(after), "$defines")
            assertEquals(globals(before), globals(after), "$defines: uniform block layout")
        }
        assertDerivativesBeforeBranch(inline(RgssFarSkip.patch(sodium)), skip)
    }
    //?}

    /** Outside the plain sampleNearest(source, uv, pixelSize), which is not called after the branch, nothing needs neighbouring pixels. */
    private fun assertDerivativesBeforeBranch(source: String, branch: String) {
        assertFalse(Regex("""\b(dFd[xy]|fwidth|texture)\w*\s*\((?<!textureLod\(|textureGrad\()""").containsMatchIn(source.substringAfter(branch)))
    }

    //? if < 26.2 {
    /*@Test
    fun `Polydium's Vulkan shader compiles and skips the same way`() {
        val own = resource("/assets/polydium/shaders/sodium/block_layer_opaque.fsh")
        assertTrue(own.indexOf("if (u_UseRGSS == 2u && blendFactor == 1.0) {") in 0 until own.indexOf(sample))
        val without = own.replace("    if (u_UseRGSS == 2u && blendFactor == 1.0) {\n        return rgssColor;\n    }\n\n", "")
        assertFalse(without == own)
        for (defines in listOf(listOf(), listOf("ALPHA_CUTOUT=0.5"), listOf("ALPHA_CUTOUT=0.01")))
            assertEquals(implicitOps(compile(GlslRelaxer.relax(inline(without)), defines, true)), implicitOps(compile(GlslRelaxer.relax(inline(own)), defines, true)), "$defines")
        assertDerivativesBeforeBranch(inline(own), "if (u_UseRGSS == 2u && blendFactor == 1.0) {")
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
        oit + listOf("OIT_ALPHA_ONLY", "OIT_DEPTH_BOUNDS"), oit + listOf("OIT_ALPHA_ONLY", "OIT_TRANSMITTANCE"), oit + "OIT_ACCUMULATE",
        listOf("IMPROVED_FOG", "CLOUDS_IN_FOG", "CHECK_WATER_MASK")) // 26.4's, unused before
    //?} else if >= 26.2 {
    /*private val variants = listOf(listOf(), listOf("ALPHA_CUTOUT=0.5"), listOf("ALPHA_CUTOUT=0.01"), listOf("USE_FOG", "USE_VERTEX_COMPRESSION"))
    *///?} else if < 26.1
    //private val variants = listOf(listOf("USE_FOG"), listOf("USE_FOG", "USE_FRAGMENT_DISCARD"))

    private fun resource(path: String) = javaClass.getResourceAsStream(path)!!.use { it.readBytes().decodeToString() }.replace("\r\n", "\n")

    private fun inline(source: String): String = Regex("""^\s*#(?:include|import|moj_import) <(\w+):([\w/]+\.glsl)>.*$""", RegexOption.MULTILINE).replace(source) {
        val (namespace, path) = it.destructured
        val file = if (path.startsWith("include/")) path else "include/$path"
        Regex.escapeReplacement(inline(resource("/assets/$namespace/shaders/$file"))).replace("\\$", "$").replace("\\\\", "\\") + "\n"
    }

    /** To SPIR-V with the game's settings; Sodium 0.8's shader is GL-only, so it is compiled for OpenGL. */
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

    private fun instructions(spirv: IntArray) = generateSequence(5) { at -> (at + (spirv[at] ushr 16)).takeIf { it < spirv.size } }
        .map { at -> spirv.copyOfRange(at, at + (spirv[at] ushr 16)) }.toList()

    /** Counts what needs implicit derivatives: OpImageSample*Implicit* (87, 89, 91, 93) and OpDPdx..OpFwidthCoarse (207-215). */
    private fun implicitOps(spirv: IntArray) = instructions(spirv).map { it[0] and 0xFFFF }.filter { it in setOf(87, 89, 91, 93) || it in 207..215 }.groupingBy { it }.eachCount()

    /** The kinds of the uniform block's members (the type opcodes, with width and sign), which the vertex shader's must match. */
    private fun globals(spirv: IntArray): List<List<Int>>? {
        val all = instructions(spirv)
        val name = all.firstOrNull { it[0] and 0xFFFF == 5 && text(it, 2) == "u_Globals" } ?: return null
        val struct = all.first { it[0] and 0xFFFF == 30 && it[1] == name[1] }
        return struct.drop(2).map { member -> all.first { it[0] and 0xFFFF in 19..30 && it[1] == member }.let { listOf(it[0]) + it.drop(2) } }
            .map { type -> if (type[0] and 0xFFFF in 23..24) type.take(1) + type.last() else type }
    }

    private fun text(words: IntArray, from: Int) = words.drop(from).flatMap { w -> (0..3).map { (w ushr (it * 8) and 0xFF).toChar() } }.takeWhile { it != '\u0000' }.joinToString("")
}
//?}
