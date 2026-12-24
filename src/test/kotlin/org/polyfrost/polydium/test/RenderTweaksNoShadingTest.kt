package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.compat.RenderTweaksNoShading

class RenderTweaksNoShadingTest {
    private val block = "layout(std140) uniform Lighting {\n    vec3 Light0_Direction;\n    vec3 Light1_Direction;\n};\n"
    private val signature = "vec4 minecraft_mix_light_separate(vec2 light, vec4 color) {"
    private val body = "\n    return color * light.x;\n}\n"

    @Test
    fun patchesOnce() {
        val patched = RenderTweaksNoShading.patchLightInclude(block + signature + body)
        assertEquals("$block$signature if (length(Light0_Direction) > 1000.0) return color;$body", patched)
        assertEquals(patched, RenderTweaksNoShading.patchLightInclude(patched))
    }

    @Test
    fun staysInsideLineComment() {
        val patched = RenderTweaksNoShading.patchLightInclude("$block// $signature\n$signature$body")
        assertEquals("$block// $signature if (length(Light0_Direction) > 1000.0) return color;\n$signature$body", patched)
    }

    @Test
    fun leavesSourcesWithoutEarlierLightingBlock() {
        for (source in listOf(signature + body, signature + body + block))
            assertEquals(source, RenderTweaksNoShading.patchLightInclude(source))
    }

    @Test
    fun patchesIrisFallback() {
        val iris = "vec4 minecraft_mix_light(vec3 lightDir0, vec3 lightDir1, vec3 normal, vec4 color) {"
        assertEquals("$block$iris if (length(Light0_Direction) > 1000.0) return color;$body", RenderTweaksNoShading.patchIrisFallback("$block$iris$body"))
    }
}
