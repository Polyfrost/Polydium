package org.polyfrost.polydium.client.perf

import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet
import net.minecraft.client.renderer.texture.TextureAtlasSprite

object SpriteSet {
    private var generation = 0

    interface Access {
        fun `polydium$sectionSprites`(section: Int): Array<TextureAtlasSprite>?

        fun `polydium$forgetSprites`()
    }

    //? if >= 26.1 && < 26.2 {
    /*fun interface SectionSprites {
        fun `polydium$animatedSprites`(): Array<TextureAtlasSprite>
    }
    *///?}

    @JvmStatic fun generation(): Int = generation

    @JvmStatic fun invalidate() {
        generation++
    }

    @JvmStatic fun <T> add(set: ReferenceOpenHashSet<T>, sprites: Array<T>?) {
        if (sprites == null) {
            return
        }
        for (sprite in sprites) {
            if (sprite != null) {
                set.add(sprite)
            }
        }
    }
}
