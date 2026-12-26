package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
/**
 * Sodium's terrain shader blends its RGSS color with a nearest sample by blendFactor. At 0.0 the RGSS samples have no
 * weight, and at 1.0, from two texels per pixel on, the nearest sample has none, so the patched shader leaves them out.
 * All of these samples use explicit LODs or gradients, so they may sit behind a branch. Others, like texture(), may
 * not: their derivatives are undefined there, so a resource pack's shader that has one is left alone.
 */
object TerrainRgss {
    private const val BLEND = "    float blendFactor = smoothstep(transitionStart, transitionEnd, maxTexelSize);\n"
    private const val NEAREST_ONLY = "    if (blendFactor == 0.0) {\n        return sampleNearest(source, uv, pixelSize, du, dv, texelScreenSize);\n    }\n"
    private const val MIX = "    vec4 nearestColor = sampleNearest(source, uv, pixelSize, du, dv, texelScreenSize);\n\n    return mix(nearestColor, rgssColor, blendFactor);\n"
    private const val RGSS_ONLY = "    if (blendFactor == 1.0) {\n        return rgssColor;\n    }\n"
    private val IMPLICIT_SAMPLE = Regex("""\btexture(?!Grad|Lod|Size)\w*\s*\(""")

    /**
     * Patches Sodium's block_layer_opaque.fsh. A part that a resource pack or a Sodium update changed stays as it is.
     */
    @JvmStatic fun patch(source: String): String {
        if (IMPLICIT_SAMPLE.containsMatchIn(source))
            return source
        return source.replace("\r\n", "\n").replace(BLEND, BLEND + NEAREST_ONLY).replace(MIX, RGSS_ONLY + MIX)
    }
}
//?}
