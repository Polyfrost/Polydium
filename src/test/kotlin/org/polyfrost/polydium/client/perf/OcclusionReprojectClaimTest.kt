package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 {
import org.joml.Matrix4f
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.PolydiumToggles
import java.util.Random

class OcclusionReprojectClaimTest {
    private fun field(name: String) = OcclusionCuller::class.java.getDeclaredField(name).apply { isAccessible = true }

    private val matrix = field("TESTED_MATRIX").get(null) as FloatArray
    private val depth = field("TESTED_DEPTH").get(null) as FloatArray
    @Suppress("UNCHECKED_CAST")
    private val pyramid = field("PYRAMID").get(null) as Array<FloatArray>
    private val buildPyramid = OcclusionCuller::class.java.getDeclaredMethod("buildPyramid").apply { isAccessible = true }

    private fun build(claim: Boolean): List<FloatArray> {
        PolydiumToggles.occlusionReprojectClaim = claim
        buildPyramid.invoke(null)
        return pyramid.map { it.copyOf() }
    }

    @Test
    fun `claimed bands build the same pyramid as the parallel stream`() {
        assumeTrue(field("REPROJECT_BANDS").getInt(null) > 1, "one band runs on the render thread alone")

        Matrix4f().perspective(Math.toRadians(70.0).toFloat(), 16f / 9f, 0.05f, 1000f, true).get(matrix)

        for (column in 0 until 16 step 4)
            matrix[column + 2] = matrix[column + 3] - matrix[column + 2]

        val random = Random(7)
        val camera = listOf("sourceX", "sourceY", "sourceZ", "testedX", "testedY", "testedZ").map(::field)
        val savedCamera = camera.map { it.getDouble(null) }
        val savedClaim = PolydiumToggles.occlusionReprojectClaim

        try {
            repeat(300) {
                for (index in depth.indices)
                    depth[index] = if (random.nextInt(8) == 0) 0f else 0.001f + random.nextFloat() * 0.05f

                field("sourceX").setDouble(null, 0.0)
                field("sourceY").setDouble(null, 0.0)
                field("sourceZ").setDouble(null, 0.0)
                field("testedX").setDouble(null, random.nextDouble() * 4 - 2)
                field("testedY").setDouble(null, random.nextDouble() * 4 - 2)
                field("testedZ").setDouble(null, random.nextDouble() * 4 - 2)

                val stream = build(false)
                val claimed = build(true)

                for (level in stream.indices)
                    assertArrayEquals(stream[level], claimed[level], "level $level")
            }
        } finally {
            camera.zip(savedCamera).forEach { (field, value) -> field.setDouble(null, value) }
            PolydiumToggles.occlusionReprojectClaim = savedClaim
        }
    }
}
//?}
