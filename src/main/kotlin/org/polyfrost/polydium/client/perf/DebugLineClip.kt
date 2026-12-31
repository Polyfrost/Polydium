package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import org.joml.Math
import org.joml.Matrix4fc

object DebugLineClip {
    private const val NEAR_VIEW_Z = -0.05F
    private const val MIN_DENOMINATOR = 1.0E-9F

    @JvmStatic fun viewZ(m: Matrix4fc, properties: Int, x: Float, y: Float, z: Float): Float {
        if ((properties and Matrix4fc.PROPERTY_IDENTITY.toInt()) != 0) {
            return z
        }
        if ((properties and Matrix4fc.PROPERTY_TRANSLATION.toInt()) != 0) {
            return Math.fma(m.m32(), 1.0F, z)
        }
        return Math.fma(m.m02(), x, Math.fma(m.m12(), y, Math.fma(m.m22(), z, m.m32() * 1.0F)))
    }

    @JvmStatic fun clip(modelView: Matrix4fc, line: FloatArray): Boolean {
        val properties = modelView.properties()
        val startDepth = viewZ(modelView, properties, line[0], line[1], line[2])
        val endDepth = viewZ(modelView, properties, line[3], line[4], line[5])
        val startBehind = startDepth > NEAR_VIEW_Z
        val endBehind = endDepth > NEAR_VIEW_Z
        if (startBehind && endBehind) {
            return false
        }
        if (startBehind || endBehind) {
            val denominator = endDepth - startDepth
            if (java.lang.Math.abs(denominator) < MIN_DENOMINATOR) {
                return false
            }
            var t = (NEAR_VIEW_Z - startDepth) / denominator
            t = if (t < 0.0F) 0.0F else java.lang.Math.min(t, 1.0F)
            val x = Math.fma(line[3] - line[0], t, line[0])
            val y = Math.fma(line[4] - line[1], t, line[1])
            val z = Math.fma(line[5] - line[2], t, line[2])
            val offset = if (startBehind) 0 else 3
            line[offset] = x
            line[offset + 1] = y
            line[offset + 2] = z
        }
        return true
    }

    @JvmStatic fun identityExact(line: FloatArray): Boolean {
        for (i in 0 until 6) {
            val bits = line[i].toRawBits()
            if (bits == 0x80000000.toInt() || (bits and 0x7FFFFFFF) >= 0x7F800000) {
                return false
            }
        }
        return true
    }
}
//?}
