package org.polyfrost.polydium.client.perf

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.math.floor

class VignetteSkipTest {
    private val asked = mutableListOf<String>()
    private val vanilla = { shader: String -> asked += shader; "vanilla" }

    @BeforeEach
    fun reload() = VignetteSkip.shadersReloaded()

    private fun skip(color: Int, enabled: Boolean = true, packOf: (String) -> String? = vanilla) = VignetteSkip.skip(enabled, color, packOf)

    /** ARGB.colorFromFloat on every version: each channel is floor(value * 255). */
    private fun color(red: Float, green: Float, blue: Float) =
        (255 shl 24) or (channel(red) shl 16) or (channel(green) shl 8) or channel(blue)

    private fun channel(value: Float) = floor(value * 255f).toInt()

    /** updateVignetteBrightness, one tick: 1% of the way to 1 - light. */
    private fun tick(brightness: Float, light: Int): Float {
        val level = light / 15f
        return brightness + ((1f - level / (4f - 3f * level)).coerceIn(0f, 1f) - brightness) * 0.01f
    }

    @Test
    fun `skips opaque black and nothing else`() {
        assertTrue(skip(0xFF000000.toInt()))
        for (color in listOf(0xFF000001, 0xFF000100, 0xFF010000, 0xFF010101, 0xFE000000, 0x00000000, 0xFFFFFFFF))
            assertFalse(skip(color.toInt()), color.toString(16))
    }

    @Test
    fun `follows the switch from one frame to the next`() {
        assertTrue(skip(VignetteSkip.INVISIBLE))
        assertFalse(skip(VignetteSkip.INVISIBLE, enabled = false))
        assertTrue(skip(VignetteSkip.INVISIBLE))
    }

    @Test
    fun `draws while a pack replaces either shader or one is missing`() {
        for (replaced in VignetteSkip.SHADERS) for (pack in listOf("file/pack.zip", null)) {
            VignetteSkip.shadersReloaded()
            assertFalse(skip(VignetteSkip.INVISIBLE) { if (it == replaced) pack else "vanilla" })
        }
    }

    @Test
    fun `knows every file the shaders include`() {
        for (shader in VignetteSkip.SHADERS) {
            val source = javaClass.getResourceAsStream("/assets/minecraft/$shader")!!.use { it.readBytes().decodeToString() }
            for (include in Regex("""^\s*#(?:include|moj_import) <(?:minecraft:)?(?:include/)?([\w/]+\.glsl)>""", RegexOption.MULTILINE).findAll(source))
                assertTrue("shaders/include/${include.groupValues[1]}" in VignetteSkip.SHADERS, "$shader: ${include.value}")
        }
    }

    @Test
    fun `looks at the packs once per shader reload`() {
        repeat(3) { assertTrue(skip(VignetteSkip.INVISIBLE)) }
        assertEquals(VignetteSkip.SHADERS.toList(), asked)
        assertTrue(skip(VignetteSkip.INVISIBLE) { "file/pack.zip" }) // not seen before the reload
        VignetteSkip.shadersReloaded()
        assertFalse(skip(VignetteSkip.INVISIBLE) { "file/pack.zip" })
        VignetteSkip.shadersReloaded()
        assertTrue(skip(VignetteSkip.INVISIBLE))
    }

    @Test
    fun `vanilla's brightness reaches exact black in full light only`() {
        var brightness = 1f
        var ticks = 0
        while (!skip(color(brightness, brightness, brightness))) {
            brightness = tick(brightness, 15)
            ticks++
        }
        assertEquals(552, ticks)
        repeat(20_000) { brightness = tick(brightness, 14) }
        assertFalse(skip(color(brightness, brightness, brightness)))
    }

    @Test
    fun `draws the world border warning on top of a black vignette`() {
        for (warning in listOf(0.004f, 0.1f, 0.5f, 1f)) {
            assertFalse(skip(color(0f, warning, warning)), "1.21.11 $warning")
            // 26.1 and later mix the warning into the brightness: red b * (1 - w), green and blue b + (1 - b) * w
            assertFalse(skip(color(0f * (1 - warning), 0f + (1 - 0f) * warning, warning)), "26.1+ $warning")
        }
    }
}
