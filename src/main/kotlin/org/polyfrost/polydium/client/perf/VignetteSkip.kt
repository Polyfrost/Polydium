//~ identifier
package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import net.minecraft.client.Minecraft
import net.minecraft.resources.Identifier

/**
 * Decides when MixinVignetteSkip may leave the HUD vignette out. Its pipeline blends color with ZERO, ONE_MINUS_SRC_COLOR
 * and vanilla's shader multiplies the texture by the vertex color, so an opaque black vertex color writes back every
 * pixel's own color: a fullscreen draw that shows nothing. Any other color, even one step from black, is drawn.
 *
 * On 1.21.11 the draw also changes the frame's alpha. Skipping it leaves that as with vanilla's Vignette option off.
 * A pack's own position_tex_color may ignore the vertex color, so the vignette is always drawn then. Render thread only.
 */
object VignetteSkip {
    internal const val INVISIBLE = 0xFF000000.toInt()
    internal val SHADERS = arrayOf(
        "shaders/core/position_tex_color.vsh", "shaders/core/position_tex_color.fsh",
        //? if >= 26.4
        "shaders/include/dynamictransforms.glsl", "shaders/include/projection.glsl",
    )
    private const val VANILLA_PACK = "vanilla"
    private var vanillaShaders: Boolean? = null

    @JvmStatic fun skip(color: Int): Boolean = skip(color) { packOf(it) }

    /**
     * packOf: the pack a shader file comes from, or null when it is missing. Asked once per shader reload.
     */
    internal fun skip(color: Int, packOf: (String) -> String?): Boolean {
        if (color != INVISIBLE)
            return false
        var vanilla = vanillaShaders
        if (vanilla == null) {
            vanilla = SHADERS.all { packOf(it) == VANILLA_PACK }
            vanillaShaders = vanilla
        }
        return vanilla
    }

    /**
     * The shaders were just loaded again, maybe from other packs.
     */
    @JvmStatic fun shadersReloaded() {
        vanillaShaders = null
    }

    private fun packOf(shader: String): String? = Minecraft.getInstance().resourceManager.getResource(Identifier.withDefaultNamespace(shader))
        .map { it.sourcePackId() }.orElse(null)
}
//?}
