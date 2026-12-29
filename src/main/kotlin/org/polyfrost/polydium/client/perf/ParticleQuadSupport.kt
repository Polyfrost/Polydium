package org.polyfrost.polydium.client.perf

//? if >= 1.21.10 {
import org.joml.Quaternionf
import org.joml.Vector3f
import org.slf4j.LoggerFactory
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged

import java.lang.reflect.Method

object ParticleQuadSupport {
    private const val SODIUM_MIXINS = "net.caffeinemc.mods.sodium."

    private val CORNER_X = floatArrayOf(1.0F, 1.0F, -1.0F, -1.0F)
    private val CORNER_Y = floatArrayOf(-1.0F, 1.0F, 1.0F, -1.0F)

    private val ROTATED = FloatArray(12)
    private val SCRATCH = Vector3f()
    private val ROTATION = Quaternionf()
    private var cached = false
    private var cachedX = 0
    private var cachedY = 0
    private var cachedZ = 0
    private var cachedW = 0

    private var batchState = 0
    private var directState = 0

    @JvmStatic fun rotatedCorners(x: Float, y: Float, z: Float, w: Float): FloatArray {
        val bx = x.toRawBits()
        val by = y.toRawBits()
        val bz = z.toRawBits()
        val bw = w.toRawBits()
        if (cached && bx == cachedX && by == cachedY && bz == cachedZ && bw == cachedW) {
            return ROTATED
        }

        ROTATION.set(x, y, z, w)
        for (corner in 0 until 4) {
            SCRATCH.set(CORNER_X[corner], CORNER_Y[corner], 0.0F).rotate(ROTATION)
            ROTATED[corner * 3] = SCRATCH.x
            ROTATED[corner * 3 + 1] = SCRATCH.y
            ROTATED[corner * 3 + 2] = SCRATCH.z
        }

        cached = true
        cachedX = bx
        cachedY = by
        cachedZ = bz
        cachedW = bw
        return ROTATED
    }

    @JvmStatic fun canBatch(renderState: Class<*>, storage: Class<*>): Boolean {
        if (batchState == 0) {
            batchState = if (scan(renderState, storage)) 1 else -1
        }
        return batchState > 0
    }

    @JvmStatic fun canWriteDirect(bufferBuilder: Class<*>): Boolean {
        if (directState == 0) {
            directState = if (scan(bufferBuilder)) 1 else -1
        }
        return directState > 0
    }

    @JvmStatic private fun scan(vararg classes: Class<*>): Boolean {
        var sodium = false
        try {
            for (type in classes) {
                for (method in type.declaredMethods) {
                    val merged = method.getAnnotation(MixinMerged::class.java)
                    if (merged == null) {
                        continue
                    }
                    val mixin = merged.mixin
                    if (mixin.startsWith(SODIUM_MIXINS)) {
                        sodium = true
                    } else if (!DirectVertexBuffers.harmless(mixin, method)) {
                        LoggerFactory.getLogger("polydium/perf").info("Particle fast path disabled: {} is modified by {}", type.name, mixin)
                        return false
                    }
                }
            }
        } catch (ignored: Throwable) {
            return false
        }
        return sodium
    }
}
//?}
