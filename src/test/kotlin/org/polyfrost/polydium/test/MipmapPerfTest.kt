package org.polyfrost.polydium.test

//? if >= 1.21.11 {
import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.platform.TextureUtil
import net.minecraft.client.renderer.texture.MipmapGenerator
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.Random

class MipmapPerfTest {
    private val coverage = MipmapGenerator::class.java
        .getDeclaredMethod("alphaTestCoverage", NativeImage::class.java, Float::class.java, Float::class.java)
        .apply { isAccessible = true }

    private fun random(seed: Long, width: Int, height: Int, opaqueBias: Int): IntArray {
        val random = Random(seed)
        return IntArray(width * height) {
            val alpha = when (random.nextInt(4 + opaqueBias)) {
                0 -> 0
                1 -> random.nextInt(256)
                2 -> 127 + random.nextInt(3)
                else -> 255
            }
            (alpha shl 24) or random.nextInt(0x1000000)
        }
    }

    private fun image(pixels: IntArray, width: Int, height: Int) = NativeImage(width, height, true).apply {
        for (i in pixels.indices) setPixel(i % width, i / width, pixels[i])
    }

    private fun referenceCoverage(pixels: IntArray, width: Int, height: Int, ref: Float, scale: Float): Float {
        fun alpha(x: Int, y: Int) = Math.clamp((pixels[x + y * width] ushr 24) / 255.0f * scale, 0.0f, 1.0f)
        var total = 0.0f
        for (y in 0 until height - 1) for (x in 0 until width - 1) {
            var hits = 0.0f
            for (sy in 0 until 4) for (sx in 0 until 4) {
                val fy = (sy + 0.5f) / 4.0f
                val fx = (sx + 0.5f) / 4.0f
                val value = alpha(x, y) * (1.0f - fx) * (1.0f - fy) + alpha(x + 1, y) * fx * (1.0f - fy) +
                    alpha(x, y + 1) * (1.0f - fx) * fy + alpha(x + 1, y + 1) * fx * fy
                if (value > ref) hits++
            }
            total += hits / 16.0f
        }
        return total / ((width - 1) * (height - 1))
    }

    private fun referenceSolidify(pixels: IntArray, width: Int, height: Int): IntArray {
        val colors = IntArray(pixels.size)
        val distances = IntArray(pixels.size) { Int.MAX_VALUE }
        val queue = ArrayDeque<Int>()
        for (x in 0 until width) for (y in 0 until height) {
            val index = x + y * width
            if (pixels[index] ushr 24 == 0) continue
            distances[index] = 0
            colors[index] = pixels[index]
            queue.add(index)
        }
        while (queue.isNotEmpty()) {
            val index = queue.removeFirst()
            for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                val x = index % width + dx
                val y = index / width + dy
                if (x < 0 || y < 0 || x >= width || y >= height) continue
                val next = x + y * width
                if (distances[next] <= distances[index] + 1) continue
                distances[next] = distances[index] + 1
                colors[next] = colors[index]
                queue.add(next)
            }
        }
        return IntArray(pixels.size) { if (pixels[it] ushr 24 == 0) colors[it] and 0xFFFFFF else pixels[it] }
    }

    @Test
    fun `alpha coverage matches vanilla`() {
        check(MipmapGenerator::class.java.declaredMethods.any { it.name.contains("polydium\$alphaTestCoverage") }) { "mixin not applied" }
        for (seed in 0L until 300L) {
            val width = 2 + (seed % 31).toInt()
            val height = 2 + (seed % 17).toInt()
            val pixels = random(seed, width, height, (seed % 9).toInt())
            image(pixels, width, height).use {
                for (ref in floatArrayOf(0.3f, 0.5f)) for (scale in floatArrayOf(0.25f, 1.0f, 1.7f, 4.0f))
                    assertEquals(referenceCoverage(pixels, width, height, ref, scale), coverage.invoke(null, it, ref, scale) as Float)
            }
        }
    }

    @Test
    fun `solidify matches vanilla`() {
        check(TextureUtil::class.java.declaredMethods.any { it.name.contains("polydium\$solidify") }) { "mixin not applied" }
        for (seed in 0L until 300L) {
            val width = 1 + (seed % 31).toInt()
            val height = 1 + (seed % 17).toInt()
            val pixels = if (seed % 25 == 0L) IntArray(width * height) else random(seed, width, height, (seed % 9).toInt())
            val expected = referenceSolidify(pixels, width, height)
            image(pixels, width, height).use {
                TextureUtil.solidify(it)
                for (i in expected.indices) assertEquals(expected[i], it.getPixel(i % width, i / width))
            }
        }
    }
}
//?}
