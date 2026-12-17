package org.polyfrost.polydium.test

//? if >= 26.1 {
import net.minecraft.SharedConstants
import net.minecraft.client.Camera
import net.minecraft.client.particle.SingleQuadParticle
import net.minecraft.client.renderer.state.level.QuadParticleRenderState
import net.minecraft.server.Bootstrap
import net.minecraft.world.phys.Vec3
import org.joml.Quaternionf
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.PolydiumToggles
import org.polyfrost.polydium.client.perf.ParticleFastExtract
import org.polyfrost.polydium.mixin.client.perf.QuadParticleRenderStateAccessor
import org.polyfrost.polydium.mixin.client.perf.QuadParticleStorageAccessor
import sun.misc.Unsafe

// The constructor never runs (instances come from Unsafe), so its arguments are never read.
@Suppress("UNCHECKED_CAST")
private fun <T> nil(): T = null as T

class ParticleFastExtractTest {
    private val unsafe = Unsafe::class.java.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null) as Unsafe

    // Built without a level: getLightCoords, the UVs and the layer are overridden, as particle classes do.
    open class TestParticle : SingleQuadParticle(nil(), 0.0, 0.0, 0.0, nil()) {
        fun place(px: Double, py: Double, pz: Double, roll: Float, size: Float) {
            xo = px - 0.25; yo = py + 0.5; zo = pz - 1.0; x = px; y = py; z = pz
            oRoll = roll * 0.5F; this.roll = roll; quadSize = size
            rCol = 0.9F; gCol = 0.4F; bCol = 0.1F; alpha = 0.75F
        }

        override fun getQuadSize(a: Float) = quadSize * (1.0F - a * 0.3F)
        override fun getLightCoords(a: Float) = 0x00A000F0 + (a * 16).toInt()
        override fun getLayer(): Layer = Layer.TRANSLUCENT
        override fun getU0() = 0.125F
        override fun getU1() = 0.25F
        override fun getV0() = 0.5F
        override fun getV1() = 0.625F
    }

    class FacingYParticle : TestParticle() {
        override fun getFacingCameraMode(): FacingCameraMode = FacingCameraMode.LOOKAT_Y
    }

    private fun camera() = (unsafe.allocateInstance(Camera::class.java) as Camera).also { camera ->
        Camera::class.java.getDeclaredField("position").apply { isAccessible = true }.set(camera, Vec3(10.5, 64.25, -3.75))
        Camera::class.java.getDeclaredField("rotation").apply { isAccessible = true }.set(camera, Quaternionf().rotationYXZ(0.7F, -0.3F, 0.0F))
    }

    private fun extract(fast: Boolean, particles: List<SingleQuadParticle>, camera: Camera): Pair<FloatArray, IntArray> {
        val state = QuadParticleRenderState()
        PolydiumToggles.particleFastExtract = fast
        try {
            // Called directly so the test fails when the fast path is absent or steps aside to the original.
            val fastExtract = if (fast) SingleQuadParticle::class.java.getDeclaredMethod("polydium\$extractFast", QuadParticleRenderState::class.java, Camera::class.java, Float::class.java).apply { isAccessible = true } else null
            for (particle in particles) {
                if (fastExtract == null) particle.extract(state, camera, 0.37F)
                else assertTrue(fastExtract.invoke(particle, state, camera, 0.37F) as Boolean)
            }
        } finally {
            PolydiumToggles.particleFastExtract = true
        }
        val storage = (state as QuadParticleRenderStateAccessor).`polydium$layers`().values.single() as QuadParticleStorageAccessor
        val n = storage.`polydium$particleCount`()
        return storage.`polydium$floatValues`().copyOf(n * 12) to storage.`polydium$intValues`().copyOf(n * 2)
    }

    @Test
    fun `fast path writes the same quads as extract`() {
        SharedConstants.tryDetectVersion()
        Bootstrap.bootStrap()
        assertTrue(ParticleFastExtract.ready())
        val particles = listOf(
            (unsafe.allocateInstance(TestParticle::class.java) as TestParticle).apply { place(12.0, 65.0, -2.0, 0.0F, 0.2F) },
            (unsafe.allocateInstance(TestParticle::class.java) as TestParticle).apply { place(9.3, 63.1, -5.5, 1.3F, 0.1F) },
            (unsafe.allocateInstance(FacingYParticle::class.java) as TestParticle).apply { place(11.0, 66.0, -4.0, 0.0F, 0.15F) },
        )
        for (particle in particles) assertTrue(ParticleFastExtract.eligible(particle.javaClass))
        val camera = camera()
        val vanilla = extract(false, particles, camera)
        val fast = extract(true, particles, camera)
        assertEquals(36, vanilla.first.size)
        assertArrayEquals(vanilla.first, fast.first)
        assertArrayEquals(vanilla.second, fast.second)
    }

    @Test
    fun `handlers are recognised with and without the Fabric mod id prefix`() {
        val op = "org.polyfrost.overflowparticles.mixin.client."
        val sodium = "net.caffeinemc.mods.sodium.mixin.features.textures.animations.tracking.TextureSheetParticleMixin"
        // Names as merged in OneClient 26.3 and 1.21.11 (from spark profiles), then as in development.
        assertEquals("$sodium#afterSetSprite", ParticleFastExtract.known(sodium, "handler\$jej000\$sodium\$afterSetSprite"))
        assertEquals("$sodium#sodium\$tickSprite", ParticleFastExtract.known(sodium, "handler\$jej000\$sodium\$tickSprite"))
        assertEquals("${op}Mixin_ParticleFading#overflowparticle\$fade", ParticleFastExtract.known("${op}Mixin_ParticleFading", "handler\$gfo000\$overflowparticles\$overflowparticle\$fade"))
        assertEquals("${op}Mixin_TrackRenderState#overflowparticles\$updateRenderingEntityState", ParticleFastExtract.known("${op}Mixin_TrackRenderState", "handler\$ggd000\$overflowparticles\$updateRenderingEntityState"))
        assertEquals("$sodium#afterSetSprite", ParticleFastExtract.known(sodium, "handler\$abc000\$afterSetSprite"))
        assertEquals("$sodium#sodium\$tickSprite", ParticleFastExtract.known(sodium, "handler\$abc000\$sodium\$tickSprite"))
        // The mixin has to match too, and helper methods are not handlers.
        assertEquals(null, ParticleFastExtract.known("${op}Mixin_ParticleScaling", "handler\$gfo000\$overflowparticles\$overflowparticle\$fade"))
        assertEquals(null, ParticleFastExtract.known("${op}Mixin_ParticleFading", "overflowparticles\$applyFade"))
    }
}
//?}
