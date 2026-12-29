package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 {
import org.joml.Matrix4f
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import java.util.Random

class OcclusionReprojectTest {
    private fun declared(name: String) = OcclusionCuller::class.java.getDeclaredField(name).apply { isAccessible = true }

    private val matrix = declared("TESTED_MATRIX").get(null) as FloatArray
    private val depth = declared("TESTED_DEPTH").get(null) as FloatArray
    private val bandFrom = declared("BAND_FROM").get(null) as IntArray
    private val bandTo = declared("BAND_TO").get(null) as IntArray
    private val target = (declared("PYRAMID").get(null) as Array<*>)[0] as FloatArray
    private val bandDepth = declared("BAND_DEPTH").get(null) as Array<*>
    private val reproject = OcclusionCuller::class.java.getDeclaredMethod("reproject").apply { isAccessible = true }

    private fun move(x: Double, y: Double, z: Double) {
        declared("testedX").setDouble(null, x)
        declared("testedY").setDouble(null, y)
        declared("testedZ").setDouble(null, z)
    }

    @AfterEach
    fun resetCamera() = move(0.0, 0.0, 0.0)

    // compares with everything the bands wrote, so rows left out of the merge show up
    private fun assertMerged() {
        val bands = bandDepth.drop(1).map { it as FloatArray }
        for (index in target.indices) {
            val nearest = bands.minOf { it[index] }
            if (nearest == Float.POSITIVE_INFINITY)
                continue
            if (target[index] > nearest)
                fail<Unit>("texel $index lost a band's depth")
            // only the first band's own rows can hold a zero that no other band wrote
            if (nearest > 0f && target[index] == 0f && index / OcclusionDepth.WIDTH >= OcclusionDepth.HEIGHT / bandFrom.size)
                fail<Unit>("texel $index was never merged")
        }
    }

    private fun fillDepth(random: Random) {
        val near = 3f + random.nextInt(4)
        for (index in depth.indices) {
            val z = -(near + (index % OcclusionDepth.WIDTH / 16 * 7 + index / OcclusionDepth.WIDTH / 12 * 13) % 40)
            depth[index] = if (random.nextInt(50) == 0) 0f else (matrix[10] * z + matrix[14]) / (matrix[11] * z + matrix[15])
        }
    }

    @Test
    fun `depth from an earlier move never leaks into the next one`() {
        assumeTrue(bandFrom.size > 1, "too few processors for more than one band")

        Matrix4f().perspective(Math.toRadians(70.0).toFloat(), 16f / 9f, 0.05f, 1000f, true).get(matrix)
        for (column in 0 until 16 step 4)
            matrix[column + 2] = matrix[column + 3] - matrix[column + 2]

        val random = Random(5)
        var spread = 0

        repeat(200) {
            fillDepth(random)
            move(random.nextDouble() * 4 - 2, random.nextDouble() * 4 - 2, random.nextDouble() * 4 - 2)
            reproject.invoke(null)
            assertMerged()
            for (band in 1 until bandFrom.size)
                spread = maxOf(spread, bandTo[band] - bandFrom[band])

            fillDepth(random)
            move(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5)
            reproject.invoke(null)
            assertMerged()
            val reused = target.copyOf()

            bandFrom.fill(0)
            bandTo.fill(OcclusionDepth.HEIGHT)
            reproject.invoke(null)

            assertArrayEquals(target, reused)
        }

        assertTrue(spread > OcclusionDepth.HEIGHT / bandFrom.size, "no band wrote outside its own rows")
    }
}
//?}
