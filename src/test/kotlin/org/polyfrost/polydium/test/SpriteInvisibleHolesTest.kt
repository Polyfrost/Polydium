package org.polyfrost.polydium.test

//? if >= 26.4 {
import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.client.renderer.chunk.ChunkSectionLayer
import net.minecraft.client.renderer.texture.MipmapStrategy
import net.minecraft.client.renderer.texture.SpriteContents
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection
import net.minecraft.client.resources.metadata.animation.FrameSize
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection
import net.minecraft.resources.Identifier
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.Optional

class SpriteInvisibleHolesTest {
    private fun sprite(
        width: Int = 16,
        strategy: MipmapStrategy = MipmapStrategy.AUTO,
        animation: AnimationMetadataSection? = null,
        height: Int = 16,
        alpha: (Int, Int) -> Int,
    ): SpriteContents {
        val image = NativeImage(width, height, false)
        for (y in 0 until height) for (x in 0 until width) image.setPixel(x, y, (alpha(x, y) shl 24) or 0x336633)
        val texture = TextureMetadataSection(false, false, strategy, 0.0f)
        return SpriteContents(Identifier.withDefaultNamespace("block/test"), FrameSize(width, 16), image, Optional.ofNullable(animation), emptyList(), Optional.of(texture))
    }

    private fun SpriteContents.layer(u1: Float = 1.0f) = ChunkSectionLayer.byTransparency(computeTransparency(0.0f, 0.0f, u1, 1.0f))

    private fun holes(hole: Int): (Int, Int) -> Int = { x, y -> if ((x * 7 + y * 3) % 5 < 2) hole else 255 }

    private fun leaves(hole: Int): (Int, Int) -> Int = { x, y -> if (x < 16) holes(hole)(x, y) else 16 }

    private fun mips(contents: SpriteContents): List<Int> = contents.use {
        it.increaseMipLevel(3)
        it.byMipLevel.drop(1).flatMap { mip -> (0 until mip.height).flatMap { y -> (0 until mip.width).map { x -> mip.getPixel(x, y) ushr 24 } } }
    }

    @Test
    fun `leaves with invisible holes use the cutout layer`() {
        sprite(alpha = holes(1)).use { assertEquals(ChunkSectionLayer.CUTOUT, it.layer()) }
        sprite(32, alpha = leaves(1)).use {
            assertEquals(ChunkSectionLayer.CUTOUT, it.layer(0.5f))
            assertEquals(ChunkSectionLayer.TRANSLUCENT, it.layer())
        }
    }

    @Test
    fun `visible translucency keeps the translucent layer`() {
        for (alpha in listOf(3, 16, 128, 254)) sprite(alpha = holes(alpha)).use { assertEquals(ChunkSectionLayer.TRANSLUCENT, it.layer()) }
        sprite { x, y -> if (x == 0 && y == 0) 1 else 128 }.use {
            assertEquals(ChunkSectionLayer.TRANSLUCENT, it.layer())
            assertTrue(it.transparency().hasTranslucent())
        }
    }

    @Test
    fun `sprites that average their mip levels keep the translucent layer`() {
        sprite(strategy = MipmapStrategy.MEAN, alpha = holes(1)).use { assertEquals(ChunkSectionLayer.TRANSLUCENT, it.layer()) }
        sprite(32) { x, y -> if (x < 16) holes(1)(x, y) else 128 }.use { assertEquals(ChunkSectionLayer.TRANSLUCENT, it.layer(0.5f)) }
    }

    @Test
    fun `animated sprites only change without interpolation`() {
        fun animation(interpolate: Boolean) = AnimationMetadataSection(Optional.empty(), Optional.empty(), Optional.empty(), 2, interpolate)
        sprite(height = 32, animation = animation(false), alpha = holes(1)).use {
            assertEquals(ChunkSectionLayer.CUTOUT, it.layer())
            assertEquals(ChunkSectionLayer.CUTOUT, it.layer(0.5f))
        }
        sprite(height = 32, animation = animation(true), alpha = holes(1)).use { assertEquals(ChunkSectionLayer.TRANSLUCENT, it.layer()) }
    }

    @Test
    fun `mip levels keep the coverage of leaves with clear holes`() {
        val invisible = mips(sprite(32, alpha = leaves(1)))
        val cutout = mips(sprite(32, strategy = MipmapStrategy.CUTOUT, alpha = leaves(1)))
        val mean = mips(sprite(32, strategy = MipmapStrategy.MEAN, alpha = leaves(1)))
        assertEquals(cutout, invisible)
        assertTrue(invisible != mean)
    }
}
//?}
