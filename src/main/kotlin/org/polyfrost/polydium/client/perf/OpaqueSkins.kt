//~ identifier
package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import com.mojang.blaze3d.platform.NativeImage
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.entity.state.AvatarRenderState
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.resources.Identifier
import net.minecraft.util.ARGB

// Vanilla blends every player skin, though hardly any has a pixel that is see-through and not cut out. Without one the
// cutout type draws the same picture, and doesn't need its faces sorted.
object OpaqueSkins {
    // Highest alpha the entity shader discards: ALPHA_CUTOUT is 0.1
    private const val DISCARDED = 25

    private val DOWNLOADED: MutableSet<Identifier> = ConcurrentHashMap.newKeySet()

    @JvmStatic fun downloaded(texture: Identifier, image: NativeImage) {
        if (isOpaque(image)) {
            DOWNLOADED.add(texture)
        } else {
            DOWNLOADED.remove(texture)
        }
    }

    internal fun isOpaque(image: NativeImage): Boolean {
        for (y in 0 until image.height) {
            for (x in 0 until image.width) {
                if (ARGB.alpha(image.getPixel(x, y)) in DISCARDED + 1..254) {
                    return false
                }
            }
        }
        return true
    }

    @JvmStatic fun renderType(type: RenderType, state: AvatarRenderState, tint: Int): RenderType =
        if (ModelInstancing.isSearching() && ARGB.alpha(tint) == 255) ModelInstancing.opaque(type, state.skin.body().texturePath()) else type

    // The type to draw with instead, or the same one
    internal fun find(type: RenderType, texture: Identifier): RenderType =
        if (type === RenderTypes.entityTranslucent(texture) && isOpaque(texture)) /*? if >= 26.1 {*/ RenderTypes.entityCutout(texture) /*?} else {*//*RenderTypes.entityCutoutNoCull(texture)*//*?}*/ else type

    private fun isOpaque(texture: Identifier): Boolean {
        if (texture in DOWNLOADED) {
            return true
        }
        // The default skins, which a resource pack may replace
        val resource = Minecraft.getInstance()?.resourceManager?.getResource(texture)?.orElse(null) ?: return false
        try {
            return resource.open().use { NativeImage.read(it) }.use { isOpaque(it) }
        } catch (ignored: IOException) {
            return false
        }
    }
}
//?}
