package org.polyfrost.polydium.client.perf

import net.minecraft.client.renderer.texture.TextureAtlasSprite
//? if < 1.21.5 {
/*import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel
import net.minecraft.client.renderer.block.model.BakedQuad
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.core.Direction
import net.minecraft.util.RandomSource

import java.util.WeakHashMap
*///?}

interface SpriteTransparencyHolder {
    fun `polydium$hasTranslucent`(): Boolean {
        throw UnsupportedOperationException()
    }
}

object SpriteTransparency {
    //? if < 1.21.5 {
    /*private val MODELS: MutableMap<BakedModel, Boolean> = WeakHashMap()
    private val RANDOM = RandomSource.create()
    *///?}

    @JvmStatic fun hasTranslucent(sprite: TextureAtlasSprite): Boolean {
        //? if >= 26.1 {
        return sprite.transparency().hasTranslucent()
        //?} else {
        /*return (sprite.contents()).`polydium$hasTranslucent`()
        *///?}
    }

    //? if < 1.21.5 {
    /*/^* True when the model has a quad that is tinted or has a translucent sprite, no quads, or emits geometry the quad lists can't show. ^/
    @JvmStatic fun modelHasTranslucent(model: BakedModel): Boolean {
        var cached: Boolean? = MODELS[model]
        if (cached == null) {
            cached = scan(model)
            MODELS.put(model, cached)
        }
        return cached
    }

    @JvmStatic private fun scan(model: BakedModel): Boolean {
        if (!(model).isVanillaAdapter) {
            return true
        }
        var empty = true
        for (i in 0..6) {
            RANDOM.setSeed(42L)
            for (quad in model.getQuads(null, if (i == 6) null else Direction.values()[i], RANDOM)) {
                empty = false
                if (quad.isTinted || hasTranslucent(quad.sprite)) {
                    return true
                }
            }
        }
        return empty
    }
    *///?}
}
