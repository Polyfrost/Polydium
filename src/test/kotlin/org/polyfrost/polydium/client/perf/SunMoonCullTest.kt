package org.polyfrost.polydium.client.perf

import org.joml.Matrix4f
import org.joml.Vector3f
import org.joml.Vector4f
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.Random
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.tan

class SunMoonCullTest {
    private val sun = 30f
    private val moon = 20f

    @BeforeEach
    fun reload() = SunMoonCull.resourcesReloaded()

    private fun rad(degrees: Float) = Math.toRadians(degrees.toDouble()).toFloat()

    private fun projection(fov: Float = 70f, aspect: Float = 16f / 9f) = Matrix4f().perspective(rad(fov), aspect, 0.05f, 1024f)

    /** Vanilla's camera: yaw 0 is south, pitch 90 straight down. */
    private fun view(yaw: Float, pitch: Float) = Matrix4f().rotateX(rad(pitch)).rotateY(rad(yaw + 180f))

    /** renderSunMoonAndStars and applyCelestialBodyTransform: angle 0 is overhead, 180 straight down. */
    private fun body(view: Matrix4f, angle: Float, size: Float) =
        Matrix4f(view).rotateY(rad(-90f)).rotateX(rad(angle)).translate(0f, 100f, 0f).scale(size, 1f, size)

    private fun culled(projection: Matrix4f, modelView: Matrix4f) = SunMoonCull.offScreen(projection.mul(modelView, Matrix4f()))

    /** A quad right ahead, turned sideways by degrees. */
    private fun turned(degrees: Float, size: Float = sun, vertical: Boolean = false): Matrix4f {
        val turn = if (vertical) Matrix4f().rotateX(rad(degrees)) else Matrix4f().rotateY(rad(degrees))
        return turn.rotateX(rad(-90f)).translate(0f, 100f, 0f).scale(size, 1f, size)
    }

    /** Whether any of a grid of points on the quad is on screen, worked out without the class under test. */
    private fun visible(combined: Matrix4f, steps: Int = 24): Boolean {
        val point = Vector4f()
        for (i in 0..steps) for (j in 0..steps) {
            combined.transform(point.set(2f * i / steps - 1f, 0f, 2f * j / steps - 1f, 1f))
            if (point.w > 0 && abs(point.x) <= point.w && abs(point.y) <= point.w) return true
        }
        return false
    }

    @Test
    fun `draws on screen`() {
        assertFalse(culled(projection(), turned(0f)))
        assertFalse(culled(projection(), body(view(0f, -90f), 0f, sun)))
        assertFalse(culled(projection(), body(view(0f, 90f), 180f, moon)))
    }

    @Test
    fun `draws partly on screen and skips just outside, on every side`() {
        val half = Math.toDegrees(atan(tan(rad(35f)) * 16f / 9f).toDouble()).toFloat()
        val quad = Math.toDegrees(atan(0.3)).toFloat()
        for ((edge, vertical) in listOf(half to false, 35f to true)) for (side in listOf(-1f, 1f)) {
            assertFalse(culled(projection(), turned(side * edge, vertical = vertical)))
            assertFalse(culled(projection(), turned(side * (edge + quad - 0.5f), vertical = vertical)))
            assertTrue(culled(projection(), turned(side * (edge + quad + 2f), vertical = vertical)))
        }
    }

    @Test
    fun `skips behind the camera`() {
        for (fov in listOf(1f, 30f, 70f, 110f, 150f))
            assertTrue(culled(projection(fov), turned(180f)), "$fov")
    }

    @Test
    fun `draws a quad larger than the screen though every corner is outside`() {
        assertFalse(culled(projection(1f), turned(0f)))
        assertFalse(culled(projection(10f), turned(5f)))
        // Standing in the quad's plane: some corners behind the camera, some ahead
        assertFalse(culled(projection(), Matrix4f().rotateX(rad(-90f)).translate(0f, 1f, 0f).scale(100f, 1f, 100f)))
    }

    @Test
    fun `draws when a matrix is broken`() {
        assertFalse(culled(Matrix4f().scale(Float.NaN), turned(180f)))
        assertFalse(culled(Matrix4f().zero(), turned(180f)))
        assertFalse(culled(projection().scale(Float.POSITIVE_INFINITY), turned(180f)))
    }

    @Test
    fun `never skips a visible quad, with bobbing, zoom, wide FOV and nausea`() {
        val random = Random(4)
        fun between(from: Float, to: Float) = from + random.nextFloat() * (to - from)
        var skipped = 0
        var offScreen = 0
        repeat(40_000) {
            val projection = projection(if (it % 4 == 0) between(0.5f, 10f) else between(10f, 175f), between(0.3f, 4f))
            // bobView and bobHurt
            projection.translate(between(-0.1f, 0.1f), between(-0.1f, 0.1f), 0f).rotateZ(rad(between(-14f, 14f))).rotateX(rad(between(-5f, 5f)))
            if (it % 3 == 0) {
                val angle = between(0f, 6.28f)
                val axis = Vector3f(0f, 0.70710677f, 0.70710677f)
                projection.rotate(angle, axis).scale(1f / between(0.3f, 1f), 1f, 1f).rotate(-angle, axis)
            }
            val quad = body(view(between(-180f, 180f), between(-90f, 90f)), between(0f, 360f), if (it % 2 == 0) sun else moon)
            val combined = projection.mul(quad, Matrix4f())
            val visible = visible(combined)
            if (SunMoonCull.offScreen(combined)) {
                skipped++
                assertFalse(visible, "$it")
            }
            if (!visible) offScreen++
        }
        assertTrue(skipped > offScreen * 0.9, "$skipped of $offScreen")
    }

    @Test
    fun `skips both looking slightly down at noon`() {
        // Noon, FOV 70: idle looks 20 degrees down at yaw 45, pan turns all the way round 10 degrees down
        val views = listOf(view(45f, 20f)) + (0 until 360).map { view(it.toFloat(), 10f) }
        for (view in views) for (aspect in listOf(4f / 3f, 16f / 9f, 21f / 9f)) {
            assertTrue(culled(projection(aspect = aspect), body(view, 0f, sun)))
            assertTrue(culled(projection(aspect = aspect), body(view, 180f, moon)))
        }
    }

    @Test
    fun `needs vanilla's own shaders, looked up once per reload`() {
        val asked = mutableListOf<String>()
        repeat(3) { assertTrue(SunMoonCull.vanillaShaders { asked += it; "vanilla" }) }
        assertEquals(SunMoonCull.SHADERS.toList(), asked)
        for (replaced in SunMoonCull.SHADERS) for (pack in listOf("file/pack.zip", null)) {
            SunMoonCull.resourcesReloaded()
            assertFalse(SunMoonCull.vanillaShaders { if (it == replaced) pack else "vanilla" })
        }
    }
}
