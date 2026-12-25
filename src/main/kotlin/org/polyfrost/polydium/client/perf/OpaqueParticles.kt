package org.polyfrost.polydium.client.perf

//? if < 26.1 {
/*//? if >= 1.21.10 {
import net.minecraft.client.particle.SingleQuadParticle
import net.minecraft.client.renderer.pipeline.RenderPipelines
//?} else {
/^import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.Tesselator
import com.mojang.blaze3d.vertex.VertexFormat
import net.minecraft.client.particle.ParticleRenderType
import net.minecraft.client.renderer.texture.TextureManager
^///?}
//? if < 1.21.10 {
/^import net.minecraft.client.particle.BlockMarker
import net.minecraft.client.particle.BreakingItemParticle
import net.minecraft.client.particle.TerrainParticle
^///?}
import net.minecraft.client.renderer.texture.TextureAtlas
import net.minecraft.client.renderer.texture.TextureAtlasSprite

@Suppress("DEPRECATION") // the game still builds its own particle layers from these constants
object OpaqueParticles {
    //? if >= 1.21.10 {
    @JvmField val TERRAIN = SingleQuadParticle.Layer(false, TextureAtlas.LOCATION_BLOCKS, RenderPipelines.OPAQUE_PARTICLE)
    @JvmField val ITEMS = SingleQuadParticle.Layer(false, TextureAtlas.LOCATION_ITEMS, RenderPipelines.OPAQUE_PARTICLE)

    @JvmStatic fun layer(layer: SingleQuadParticle.Layer, sprite: TextureAtlasSprite, alpha: Float): SingleQuadParticle.Layer {
        if (alpha < 1.0F) {
            return layer
        }
        if (layer === SingleQuadParticle.Layer.TERRAIN) {
            return if (SpriteTransparency.hasTranslucent(sprite)) layer else TERRAIN
        }
        if (layer === SingleQuadParticle.Layer.ITEMS) {
            return if (SpriteTransparency.hasTranslucent(sprite)) layer else ITEMS
        }
        return layer
    }
    //?} else {
    /^@JvmField val TERRAIN_SHEET: ParticleRenderType = object : ParticleRenderType {
        override fun begin(tesselator: Tesselator, textureManager: TextureManager): BufferBuilder {
            RenderSystem.disableBlend()
            RenderSystem.depthMask(true)
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS)
            return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE)
        }

        override fun toString(): String = "POLYDIUM_TERRAIN_SHEET_OPAQUE"
    }
    ^///?}

    //? if < 1.21.10 {
    /^// The engine groups a particle by this type once, when it is added, so a subclass that fades later could never leave the opaque group. Only exact vanilla classes, which never fade, qualify.
    @JvmStatic fun renderType(type: ParticleRenderType, sprite: TextureAtlasSprite?, alpha: Float, particle: Class<*>): ParticleRenderType {
        val neverFades = particle === TerrainParticle::class.java || particle === BreakingItemParticle::class.java || particle === BlockMarker::class.java
        return if (type === ParticleRenderType.TERRAIN_SHEET && neverFades && alpha >= 1.0F && sprite != null && !SpriteTransparency.hasTranslucent(sprite)) TERRAIN_SHEET else type
    }
    ^///?}
}
*///?}
