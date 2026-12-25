package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 && sodium {
import it.unimi.dsi.fastutil.HashCommon
import net.caffeinemc.mods.sodium.api.texture.SpriteUtil
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.Material
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.parameters.AlphaCutoffParameter
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkVertexEncoder
import net.minecraft.client.renderer.texture.TextureAtlasSprite

object SectionBounds {
    private const val ORIGIN = 8
    private const val MAX_BITS = 31
    private const val BITS = 5
    private const val MIX = 0x9E3779B97F4A7C15uL.toLong()
    private val TRACKED = ThreadLocal.withInitial(::Tracked)

    @JvmField val FULL: Int = pack(0.0F, 0.0F, 0.0F, 16.0F, 16.0F, 16.0F)

    private val UNTRACKED = pack((-ORIGIN).toFloat(), (-ORIGIN).toFloat(), (-ORIGIN).toFloat(), (MAX_BITS + 1 - ORIGIN).toFloat(), (MAX_BITS + 1 - ORIGIN).toFloat(), (MAX_BITS + 1 - ORIGIN).toFloat())

    @JvmStatic fun tracked(): Tracked = TRACKED.get()

    @JvmStatic fun include(tracked: Tracked, vertices: Array<ChunkVertexEncoder.Vertex>, materialBits: Int, pass: Int, translucent: Boolean) {
        val extent = tracked.extent
        var minX = extent[0]
        var minY = extent[1]
        var minZ = extent[2]
        var maxX = extent[3]
        var maxY = extent[4]
        var maxZ = extent[5]
        var hash = pass.toLong()

        for (vertex in vertices) {
            val x = vertex.x
            val y = vertex.y
            val z = vertex.z

            if (x < minX) minX = x
            if (y < minY) minY = y
            if (z < minZ) minZ = z
            if (x > maxX) maxX = x
            if (y > maxY) maxY = y
            if (z > maxZ) maxZ = z

            if (translucent)
                continue

            hash = (hash xor ((x.toRawBits().toLong() shl 32) or Integer.toUnsignedLong(y.toRawBits()))) * MIX
            hash = (hash xor ((z.toRawBits().toLong() shl 32) or Integer.toUnsignedLong(vertex.u.toRawBits()))) * MIX
            hash = (hash xor ((vertex.v.toRawBits().toLong() shl 32) or Integer.toUnsignedLong((vertex.color and 0xFF000000.toInt()) or materialBits))) * MIX
        }

        extent[0] = minX
        extent[1] = minY
        extent[2] = minZ
        extent[3] = maxX
        extent[4] = maxY
        extent[5] = maxZ

        if (!translucent)
            tracked.shape += HashCommon.murmurHash3(hash)

        if (tracked.animatedAhead) {
            tracked.animatedAhead = false

            if (!translucent)
                tracked.includeAnimated(vertices)
        }

        tracked.lastOpaque = if (translucent) null else vertices
    }

    // For renderers that push a quad before adding its sprite.
    @JvmStatic fun spritePushed(sprite: TextureAtlasSprite, material: Material) {
        if (!isAnimatedCutout(sprite, material))
            return

        val tracked = TRACKED.get()

        val lastOpaque = tracked.lastOpaque
        if (lastOpaque != null)
            tracked.includeAnimated(lastOpaque)
    }

    @JvmStatic fun spriteAhead(sprite: TextureAtlasSprite, material: Material) {
        if (isAnimatedCutout(sprite, material))
            TRACKED.get().animatedAhead = true
    }

    @JvmStatic fun quadDiscarded() {
        TRACKED.get().animatedAhead = false
    }

    @JvmStatic private fun isAnimatedCutout(sprite: TextureAtlasSprite, material: Material): Boolean = (material.isTranslucent || material.alphaCutoff != AlphaCutoffParameter.ZERO) && SpriteUtil.INSTANCE.hasAnimation(sprite)

    @JvmStatic fun takeAnimated(): Int {
        val tracked = TRACKED.get()

        if (tracked.decided && !tracked.active)
            return UNTRACKED

        val animated = tracked.animated

        return if (animated[0] > animated[3]) 0 else pack(animated[0], animated[1], animated[2], animated[3], animated[4], animated[5])
    }

    @JvmStatic fun take(): Long {
        val tracked = TRACKED.get()
        val extent = tracked.extent
        val packed = if (tracked.decided && !tracked.active) UNTRACKED.toLong() else if (extent[0] > extent[3]) 0L else ((tracked.shape xor (tracked.shape ushr Integer.SIZE)) shl Integer.SIZE) or pack(extent[0], extent[1], extent[2], extent[3], extent[4], extent[5]).toLong()

        tracked.reset()

        return packed
    }

    @JvmStatic fun min(bounds: Int, axis: Int): Int = ((bounds ushr (axis * BITS)) and MAX_BITS) - ORIGIN

    @JvmStatic fun max(bounds: Int, axis: Int): Int = ((bounds ushr ((axis + 3) * BITS)) and MAX_BITS) - ORIGIN + 1

    @JvmStatic private fun pack(minX: Float, minY: Float, minZ: Float, maxX: Float, maxY: Float, maxZ: Float): Int = ((((lower(minX) or (lower(minY) shl BITS)) or (lower(minZ) shl (BITS * 2))) or (upper(maxX) shl (BITS * 3))) or (upper(maxY) shl (BITS * 4))) or (upper(maxZ) shl (BITS * 5))

    @JvmStatic private fun lower(value: Float): Int = Math.clamp((Math.floor(value.toDouble()).toInt() + ORIGIN).toLong(), 0, MAX_BITS)

    @JvmStatic private fun upper(value: Float): Int = Math.clamp((Math.ceil(value.toDouble()).toInt() + ORIGIN - 1).toLong(), 1, MAX_BITS)

    class Tracked {
        @JvmField internal val extent = FloatArray(6)

        @JvmField internal val animated = FloatArray(6)

        @JvmField internal var lastOpaque: Array<ChunkVertexEncoder.Vertex>? = null

        @JvmField internal var shape = 0L

        @JvmField internal var animatedAhead = false

        @JvmField internal var decided = false

        @JvmField internal var active = false

        init {
            this.reset()
        }

        fun active(): Boolean {
            if (!this.decided) {
                this.decided = true
                this.active = !IrisShaders.packInUse()
            }

            return this.active
        }

        internal fun includeAnimated(vertices: Array<ChunkVertexEncoder.Vertex>) {
            for (vertex in vertices) {
                this.animated[0] = Math.min(this.animated[0], vertex.x)
                this.animated[1] = Math.min(this.animated[1], vertex.y)
                this.animated[2] = Math.min(this.animated[2], vertex.z)
                this.animated[3] = Math.max(this.animated[3], vertex.x)
                this.animated[4] = Math.max(this.animated[4], vertex.y)
                this.animated[5] = Math.max(this.animated[5], vertex.z)
            }
        }

        internal fun reset() {
            this.shape = 0L
            this.lastOpaque = null
            this.animatedAhead = false
            this.decided = false

            for (axis in 0 until 3) {
                this.extent[axis] = Float.POSITIVE_INFINITY
                this.extent[axis + 3] = Float.NEGATIVE_INFINITY
                this.animated[axis] = Float.POSITIVE_INFINITY
                this.animated[axis + 3] = Float.NEGATIVE_INFINITY
            }
        }
    }

    interface Holder {
        fun `polydium$getBounds`(): Long

        fun `polydium$getAnimatedBounds`(): Int
    }

    fun interface PassHolder {
        fun `polydium$setPass`(pass: Int, translucent: Boolean)
    }
}
//?}
